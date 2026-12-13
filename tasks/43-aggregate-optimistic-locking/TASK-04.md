# Задание 04. Конфликт при одновременном обновлении OrderItem

- Тема: Optimistic locking для агрегата
- Difficulty: 4/10
- Что нужно сделать:
  1. Уточните сервис из задания 03: реализуйте метод
     `Map<String, Object> itemUpdateConflictReport(Long itemId, int winnerQty, int staleQty)`
     — детерминированная симуляция одновременного обновления СТРОКИ
     ЭЛЕМЕНТА тремя транзакциями (как в задании 03, но объект —
     `OrderItem`):
     - **L**: своя транзакция — `orderItemRepository.findById(itemId)`,
       запомнить версию элемента w0 (корень не трогать);
     - **W**: своя транзакция — свежая загрузка элемента,
       `setQuantity(winnerQty)`, `save` → COMMIT (w0 → w0+1);
     - **C**: своя транзакция — `orderItemRepository.save(staleItem)` →
       COMMIT → поймать исключение;
     - после конфликта перечитать состояние БД (элемент И корень) и
       собрать отчёт.
     - отчёт:
       - `exceptionName` (String) — "ObjectOptimisticLockingFailureException";
       - `conflictDetected` (Boolean) — true;
       - `winnerQtyKept` (Boolean) — quantity в БД = winnerQty (true);
       - `staleQtyLost` (Boolean) — stale-quantity отсутствует (true);
       - `finalVersion` (Long) — версия элемента = w0+1 (1);
       - `rootVersionUnchanged` (Boolean) — версия корня осталась 0
         (конфликт касался только строки элемента; true).
  2. Иные методы не изменяйте.
- Тест создаёт товар, заказ с одним элементом (qty=2, версии 0/0),
  вызывает `itemUpdateConflictReport(itemId, 7, 3)` и проверяет отчёт
  (имя исключения, conflictDetected, winnerQtyKept, staleQtyLost,
  finalVersion=1, rootVersionUnchanged) и состояние БД: `quantity` = 7,
  `order_items.version` = 1, `orders.version` = 0.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK04Test#staleItemUpdateLosesWithConflict
```
