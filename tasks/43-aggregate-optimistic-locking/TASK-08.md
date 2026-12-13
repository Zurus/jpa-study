# Задание 08. Атомарность при конфликте

- Тема: Optimistic locking для агрегата
- Difficulty: 8/10
- Что нужно сделать:
  1. Уточните сервис из задания 07: реализуйте метод
     `Map<String, Object> atomicityReport(Long orderId, Long productId, int quantity, String price, String winnerStatus, String staleTotal)`
     — лоузер в ОДНОЙ операции меняет ДВА факта агрегата (totalAmount
     И добавляет элемент) на stale-снапшоте; при конфликте оба факта
     должны откатиться вместе — частичного применения быть не может:
     - **L**: своя транзакция — `findById` + `order.getItems().size()`,
       запомнить v0, total0, количество элементов; ВНЕ транзакции на
       детэч-агрегате: `setTotalAmount(new BigDecimal(staleTotal))` И
       добавить новый `OrderItem` (product, quantity, price,
       `order` = детэч-корень) в `items`;
     - **W**: своя транзакция — свежая загрузка корня,
       `setStatus(OrderStatus.valueOf(winnerStatus))`, `save` → COMMIT
       (v0 → v0+1);
     - **C**: своя транзакция — `orderRepository.save(staleOrder)` →
       COMMIT → поймать исключение;
     - после конфликта перечитать состояние БД и собрать отчёт.
     - отчёт:
       - `exceptionName` (String) — "ObjectOptimisticLockingFailureException";
       - `conflictDetected` (Boolean) — true;
       - `totalUnchanged` (Boolean) — totalAmount в БД = total0
         (stale-сумма не прижилась; true);
       - `addedItemAbsent` (Boolean) — добавленный элемент в БД
         отсутствует (количество не изменилось; true);
       - `winnerStatusKept` (Boolean) — статус = winnerStatus (true);
       - `finalVersion` (Long) — v0+1 (1).
  2. Иные методы не изменяйте.
- Тест создаёт два товара и заказ с одним элементом A (p1, qty=2,
  price=10.00, total=20.00), вызывает
  `atomicityReport(orderId, p2, 1, "5.00", "CONFIRMED", "55.00")` и
  проверяет отчёт (имя исключения, conflictDetected, totalUnchanged,
  addedItemAbsent, winnerStatusKept, finalVersion=1) и состояние БД:
  элементов ровно 1, `total_amount` = 20.00, `status` = CONFIRMED,
  `version` = 1.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK08Test#conflictingAggregateChangeIsAtomic
```
