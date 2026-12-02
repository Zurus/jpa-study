# Задание 09. Отчёт: INSERT-батчи + UPDATE-батчи + логические UPDATE
- Тема: JDBC batching и saveAll()
- Difficulty: 9/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод
`Map<String, Object> updateBatchesReport(int n, int batchSize)`.
Как в задании 08, соберите отдельный SessionFactory (H2 in-memory,
своё имя БД, create-drop, `hibernate.jdbc.batch_size=batchSize`,
`hibernate.generate_statistics=true`, сущность `StockMove`,
ваш ConnectionProvider со счётчиком executeBatch). В одной
транзакции: persist n штук `StockMove.of("T26-09", i)` → flush →
запомните счётчик INSERT-батчей; затем загрузите все движения
(`s.createQuery("from StockMove", StockMove.class).list()`),
у каждого увеличьте delta на 1 → flush → число UPDATE-батчей
равно приросту счётчика. Завершите транзакцию, соберите и
верните Map с ключами: `rows` (Long) — n; `insertBatches` (Long) —
число executeBatch на вставках; `updateBatches` (Long) — число
executeBatch на обновлениях; `logicalUpdates` (Long) —
`sessionFactory.getStatistics().getEntityUpdateCount()`.
Закройте фабрику.
- Стартовый код:
```java
    // TODO: тема 26, задание 09
    // Map<String, Object> updateBatchesReport(int n, int batchSize)
    // фабрика как в задании 08 + applySetting("hibernate.generate_statistics", "true");
    // tx:
    //   persist n StockMove.of("T26-09", i); flush();
    //   long insertBatches = счётчик;
    //   List<StockMove> all = s.createQuery("from StockMove", StockMove.class).list();
    //   у каждого delta++; flush();
    //   long updateBatches = счётчик - insertBatches;
    //   commit();
    // отчёт: rows / insertBatches / updateBatches / logicalUpdates
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK09Test#insertAndUpdateBatchesReport
```
- Критерий приёмки:
Тест проходит: для (n=25, batchSize=10) отчёт = rows 25,
insertBatches 3, updateBatches 3, logicalUpdates 25; для
(n=15, batchSize=10) — rows 15, insertBatches 2, updateBatches 2,
logicalUpdates 15. JDBC-батчи посчитаны по-настоящему (ceil(25/10)=3,
ceil(15/10)=2), а логические обновления взяты из статистики.
- Подсказка (не решение):
Счётчик ведите общий на фабрику, а в отчёте считайте ПРИРОСТЫ:
снимите значение после первого flush, затем после второго.
`generate_statistics=true` нужен, чтобы `getStatistics()` не был
пустым; статистика новой фабрики чистая, поэтому логическое
число UPDATE за транзакцию — это и есть `getEntityUpdateCount()`
после commit.
