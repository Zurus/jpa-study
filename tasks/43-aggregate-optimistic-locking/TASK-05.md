# Задание 05. Конфликт при добавлении OrderItem

- Тема: Optimistic locking для агрегата
- Difficulty: 5/10
- Что нужно сделать:
  1. Уточните сервис из задания 04: реализуйте метод
     `Map<String, Object> addItemConflictReport(Long orderId, Long productId, int quantity, String price, String winnerStatus)`
     — детерминированная симуляция: лоузер добавляет элемент на
     stale-снапшоте, в то время как корень успели обновить. ВАЖНО:
     сам по себе INSERT новой строки `order_items` строку `orders` НЕ
     обновляет — конфликт возникает на UPDATE корня со stale-версией,
     который лоузер получает, пересчитав `totalAmount` (конвенция
     тем 36/37: каждая мутация агрегата пересчитывает total).
     Сценарий тремя транзакциями:
     - **L**: своя транзакция — `findById` + `order.getItems().size()`,
       запомнить v0, total0, количество элементов; ВНЕ транзакции
       (на детэч-агрегате): добавить новый `OrderItem`
       (product = `productRepository.getReferenceById(productId)`,
       quantity, price, `order` = детэч-корень) в `items` и
       пересчитать `totalAmount` = сумма quantity × price по элементам;
     - **W**: своя транзакция — свежая загрузка корня,
       `setStatus(OrderStatus.valueOf(winnerStatus))`, `save` → COMMIT
       (v0 → v0+1);
     - **C**: своя транзакция — `orderRepository.save(staleOrder)` →
       COMMIT → поймать исключение (UPDATE корня со stale-версией
       отклоняется, INSERT элемента откатывается вместе с ним);
     - после конфликта перечитать состояние БД и собрать отчёт.
     - отчёт:
       - `exceptionName` (String) — "ObjectOptimisticLockingFailureException";
       - `conflictDetected` (Boolean) — true;
       - `itemNotInserted` (Boolean) — количество элементов в БД не
         изменилось (true);
       - `totalUnchanged` (Boolean) — totalAmount в БД = total0 (true);
       - `winnerStatusKept` (Boolean) — статус = winnerStatus (true);
       - `finalVersion` (Long) — v0+1 (1).
  2. Иные методы не изменяйте.
- Тест создаёт два товара и заказ с одним элементом A (p1, qty=2,
  price=10.00, total=20.00), вызывает
  `addItemConflictReport(orderId, p2, 1, "5.00", "CONFIRMED")` и
  проверяет отчёт (имя исключения, conflictDetected, itemNotInserted,
  totalUnchanged, winnerStatusKept, finalVersion=1) и состояние БД:
  элементов ровно 1 (новый не появился), `total_amount` = 20.00,
  `status` = CONFIRMED, `version` = 1.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK05Test#staleAddItemRollsBackOnConflict
```
