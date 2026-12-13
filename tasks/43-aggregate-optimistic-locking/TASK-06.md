# Задание 06. Конфликт при удалении OrderItem

- Тема: Optimistic locking для агрегата
- Difficulty: 6/10
- Что нужно сделать:
  1. Уточните сервис из задания 05: реализуйте метод
     `Map<String, Object> removeItemConflictReport(Long orderId, String winnerStatus)`
     — детерминированная симуляция: лоузер удаляет элемент на
     stale-снапшоте (orphanRemoval), пока корень успели обновить.
     Как и в задании 05, сам DELETE строки `order_items` строку
     `orders` не обновляет — конфликт даёт UPDATE корня со
     stale-версией, который лоузер получает, пересчитав
     `totalAmount` после удаления. Сценарий тремя транзакциями:
     - **L**: своя транзакция — `findById` + `order.getItems().size()`,
       запомнить v0, total0, количество элементов; ВНЕ транзакции:
       удалить элемент из коллекции (`items.remove(…)`),
       пересчитать `totalAmount` по оставшимся элементам;
     - **W**: своя транзакция — свежая загрузка корня,
       `setStatus(OrderStatus.valueOf(winnerStatus))`, `save` → COMMIT
       (v0 → v0+1);
     - **C**: своя транзакция — `orderRepository.save(staleOrder)` →
       COMMIT → поймать исключение (UPDATE корня отклоняется, DELETE
       элемента откатывается вместе с ним);
     - после конфликта перечитать состояние БД и собрать отчёт.
     - отчёт:
       - `exceptionName` (String) — "ObjectOptimisticLockingFailureException";
       - `conflictDetected` (Boolean) — true;
       - `itemStillExists` (Boolean) — удалённый элемент в БД остался
         (количество не изменилось; true);
       - `totalUnchanged` (Boolean) — totalAmount в БД = total0 (true);
       - `winnerStatusKept` (Boolean) — статус = winnerStatus (true);
       - `finalVersion` (Long) — v0+1 (1).
  2. Иные методы не изменяйте.
- Тест создаёт товар и заказ с одним элементом (p1, qty=2, price=10.00,
  total=20.00), вызывает `removeItemConflictReport(orderId, "CONFIRMED")`
  и проверяет отчёт (имя исключения, conflictDetected, itemStillExists,
  totalUnchanged, winnerStatusKept, finalVersion=1) и состояние БД:
  элемент в БД остался (1), `total_amount` = 20.00, `status` =
  CONFIRMED, `version` = 1.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK06Test#staleRemoveItemRollsBackOnConflict
```
