# Задание 03. Конфликт при одновременном обновлении Order

- Тема: Optimistic locking для агрегата
- Difficulty: 3/10
- Что нужно сделать:
  1. Уточните сервис из задания 02: реализуйте метод
     `Map<String, Object> orderUpdateConflictReport(Long orderId, String winnerStatus, String staleStatus)`
     — детерминированная симуляция одновременного обновления корня
     ТРЁМИ транзакциями `TransactionTemplate` (без потоков, паттерн —
     в README):
     - **L**: своя транзакция — `findById`, инициализация коллекции
       (`order.getItems().size()`), запомнить версию v0;
     - **W**: своя транзакция — свежая загрузка,
       `setStatus(OrderStatus.valueOf(winnerStatus))`, `save` → COMMIT
       (v0 → v0+1);
     - **C**: своя транзакция — `orderRepository.save(staleOrder)` →
       COMMIT → поймать исключение на границе `tx.execute`
       (`ObjectOptimisticLockingFailureException`);
     - после конфликта перечитать состояние БД и собрать отчёт.
     - отчёт:
       - `exceptionName` (String) — `getClass().getSimpleName()`
         пойманного исключения ("ObjectOptimisticLockingFailureException");
       - `conflictDetected` (Boolean) — конфликт пойман (true);
       - `winnerStatusKept` (Boolean) — статус в БД = winnerStatus (true);
       - `staleStatusLost` (Boolean) — stale-статус в БД отсутствует (true);
       - `finalVersion` (Long) — версия корня = v0+1 (1).
  2. Иные методы не изменяйте.
- Суть: проигравшая сторона держит снапшот корня с устаревшей версией;
  её UPDATE отклоняется, коммит откатывается, выигравшее значение
  остаётся.
- Тест создаёт товар и заказ (NEW, версия 0), вызывает
  `orderUpdateConflictReport(orderId, "CONFIRMED", "CANCELLED")` и
  проверяет отчёт (имя исключения, conflictDetected, winnerStatusKept,
  staleStatusLost, finalVersion=1) и состояние БД: `status` = CONFIRMED,
  `version` = 1.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK03Test#staleRootUpdateLosesWithConflict
```
