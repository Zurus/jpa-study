# Задание 10. Финал: SEQUENCE батчится, IDENTITY — ни одного executeBatch
- Тема: JDBC batching и saveAll()
- Difficulty: 10/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод
`Map<String, Object> identityVsSequenceReport(int n, int batchSize)`.
Соберите ОДИН отдельный SessionFactory (H2 in-memory, своё имя БД,
create-drop, `hibernate.jdbc.batch_size=batchSize`,
ConnectionProvider со счётчиком executeBatch) с ДВУМЯ сущностями:
`StockMove` (SEQUENCE) и `StockMoveIdentity` (IDENTITY).
В первой транзакции persist n штук `StockMove.of("T26-10", i)`
→ flush → commit: число SEQ-батчей равно счётчику после flush.
Во второй транзакции persist n штук
`StockMoveIdentity.of("T26-10", i)` → flush → commit: число
IDENTITY-батчей равно приросту счётчика (ожидается 0 — каждый
IDENTITY-INSERT выполняется отдельным executeUpdate,
executeBatch не вызывается). После commit посчитайте строки
нативными запросами (`createNativeQuery("select count(*) from stock_moves")`
и `... from stock_moves_identity`) и закройте фабрику. Верните Map
с ключами: `seqRows` (Long), `idRows` (Long), `seqInsertBatches` (Long),
`idInsertBatches` (Long).
- Стартовый код:
```java
    // TODO: тема 26, задание 10
    // Map<String, Object> identityVsSequenceReport(int n, int batchSize)
    // одна фабрика: StockMove + StockMoveIdentity, batch_size=batchSize,
    // ваш ConnectionProvider со счётчиком executeBatch
    // tx 1: persist n StockMove.of("T26-10", i); flush();
    //       long seqBatches = счётчик; commit();
    // tx 2: persist n StockMoveIdentity.of("T26-10", i); flush();
    //       long idBatches = счётчик - seqBatches; commit();
    // seqRows/idRows — нативные count(*) по таблицам; закрыть фабрику;
    // отчёт: seqRows / idRows / seqInsertBatches / idInsertBatches
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK10Test#sequenceBatchesIdentityDoesNot
```
- Критерий приёмки:
Тест проходит: для (n=30, batchSize=10) — seqRows 30, idRows 30,
seqInsertBatches 3, idInsertBatches 0; для (n=20, batchSize=10) —
seqRows 20, idRows 20, seqInsertBatches 2, idInsertBatches 0.
В одной и той же фабрике, при одном и том же batch_size:
SEQUENCE-вставки складываются в ceil(n/10) JDBC-пакетов, а
IDENTITY-вставки не вызывают executeBatch ни разу.
- Подсказка (не решение):
Две сущности — одна фабрика, две таблицы, счётчик общий:
читайте его ДО первой flush (0), ПОСЛЕ первой flush и ПОСЛЕ второй.
IDENTITY-вставки не увеличивают счётчик — они идут через
`executeUpdate()` у того же проксированного PreparedStatement,
но не через `executeBatch()`, поэтому ветка-счётчик их не видит.
Не забудьте закрыть SessionFactory в finally: в нём живёт
pool подключений к H2.
