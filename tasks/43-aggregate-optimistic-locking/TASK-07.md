# Задание 07. Конфликт при изменении totalAmount

- Тема: Optimistic locking для агрегата
- Difficulty: 7/10
- Что нужно сделать:
  1. Уточните сервис из задания 06: реализуйте метод
     `Map<String, Object> totalAmountConflictReport(Long orderId, String winnerTotal, String staleTotal)`
     — детерминированная симуляция одновременного изменения
     `totalAmount` корня (то же, что задание 03, но изменяемое поле —
     `totalAmount`, а не статус):
     - **L**: своя транзакция — `findById`, запомнить v0; ВНЕ
       транзакции на детэч-агрегате: `setTotalAmount(new
       BigDecimal(staleTotal))`;
     - **W**: своя транзакция — свежая загрузка, `setTotalAmount(new
       BigDecimal(winnerTotal))`, `save` → COMMIT (v0 → v0+1);
     - **C**: своя транзакция — `orderRepository.save(staleOrder)` →
       COMMIT → поймать исключение;
     - после конфликта перечитать состояние БД и собрать отчёт.
     - отчёт:
       - `exceptionName` (String) — "ObjectOptimisticLockingFailureException";
       - `conflictDetected` (Boolean) — true;
       - `finalTotal` (BigDecimal) — totalAmount в БД (= winnerTotal);
       - `staleTotalLost` (Boolean) — stale-сумма в БД отсутствует (true);
       - `finalVersion` (Long) — v0+1 (1).
  2. Иные методы не изменяйте.
- Тест создаёт товар и заказ с одним элементом (p1, qty=2, price=10.00,
  total=20.00), вызывает
  `totalAmountConflictReport(orderId, "30.00", "99.00")` и проверяет
  отчёт (имя исключения, conflictDetected, finalTotal=30.00,
  staleTotalLost, finalVersion=1) и состояние БД: `total_amount` =
  30.00, `version` = 1.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK07Test#staleTotalUpdateLosesWithConflict
```
