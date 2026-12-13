# Задание 09. Конфликт при синхронизации коллекции

- Тема: Optimistic locking для агрегата
- Difficulty: 9/10
- Что нужно сделать:
  1. Уточните сервис из задания 08: реализуйте метод
     `Map<String, Object> concurrentSyncReport(Long orderId, List<OrderItemDto> syncA, List<OrderItemDto> syncB)`
     — две «одновременные» синхронизации элементов заказа: одна
     (syncB) стартовала на stale-снапшоте, вторая (syncA) — по
     свежему состоянию и успела закоммититься. Предмет задания — НЕ
     алгоритм diff (механика тем 36/37), а конфликт версии корня при
     синхронизации: весь diff лоузера откатывается целиком.
     Сценарий:
     - **L (syncB)**: своя транзакция — `findById` +
       `order.getItems().size()`, запомнить v0; ВНЕ транзакции применить
       к детэч-агрегату минимальный diff syncB (как в теме 37:
       `id == null` — создать элемент с productId/quantity/price;
       `id != null` и принадлежит заказу — обновить quantity/price;
       элементы, которых нет в списке, — удалить; чужие id — игнорировать)
       и пересчитать `totalAmount` по оставшимся элементам. Запомните
       число операций лоузера (created + updated + deleted);
     - **W (syncA)**: своя транзакция — свежая загрузка, применить тот
       же diff к syncA, пересчитать `totalAmount`, `save` → COMMIT
       (v0 → v0+1);
     - **C**: своя транзакция — `orderRepository.save(staleOrder)` →
       COMMIT → поймать исключение (UPDATE корня со stale-версией
       отклоняется, весь diff syncB откатывается);
     - после конфликта перечитать состояние БД и собрать отчёт.
     - отчёт:
       - `exceptionName` (String) — "ObjectOptimisticLockingFailureException";
       - `winnerSync` (String) — "A";
       - `loserSync` (String) — "B";
       - `loserConflict` (Boolean) — true;
       - `finalItemCount` (Long) — количество элементов в БД (=
         количеству элементов в результате syncA; 2);
       - `finalTotal` (BigDecimal) — totalAmount в БД (= пересчитанной
         сумме syncA; 35.00);
       - `loserOperationsRolledBack` (Long) — число операций diff
         syncB, откатившихся при конфликте (2).
  2. Иные методы не изменяйте.
- Тест создаёт два товара и заказ с одним элементом A (p1, qty=2,
  price=10.00, total=20.00; id элемента читается из БД), вызывает
  `concurrentSyncReport(orderId, syncA, syncB)`, где syncA =
  [A обновлённый (qty=3), новый (p2, qty=1, price=5.00)], syncB =
  [новый (p1, qty=7, price=1.00)] (против stale-снапшота это создание 1
  + удаление A = 2 операции), и проверяет отчёт (имя исключения,
  winnerSync="A", loserSync="B", loserConflict, finalItemCount=2,
  finalTotal=35.00, loserOperationsRolledBack=2) и состояние БД:
  элементов ровно 2, `total_amount` = 35.00, `version` = 1.
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t43.TASK09Test#concurrentSyncLoserIsFullyRolledBack
```
