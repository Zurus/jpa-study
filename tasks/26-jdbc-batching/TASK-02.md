# Задание 02. batch_size=10: 30 INSERT = 1 SQL-выражение, логических — 30
- Тема: JDBC batching и saveAll()
- Difficulty: 2/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод
`Map<String, Object> insertSqlReport(int n)`. Внутри метода:
(1) возьмите статистику Hibernate (`em.unwrap(Session.class)` →
`getSessionFactory().getStatistics()`) и обнулите её (`st.clear()`);
(2) откройте окно перехвата `SqlCapture.start()`;
(3) в одной транзакции (`TransactionTemplate`) сохраните `saveAll`
n штук `StockMove.of("T26-02", i)`;
(4) закройте окно `SqlCapture.stop()` и соберите отчёт — Map с
ключами: `rows` (Integer) — сколько строк в таблице
`stock_moves` после сохранения; `insertStatements` (Integer) —
сколько выражений `insert into stock_moves` (без учёта регистра,
пробельные сведены) есть в перехваченном SQL; `logicalInserts`
(Long) — `st.getEntityInsertCount()` (сколько вставок увидел
Hibernate логически). Тест запускается в контексте с
`spring.jpa.properties.hibernate.jdbc.batch_size=10` и проверяет:
rows=30, insertStatements=1 (весь пакет ушёл одним prepared
statement), logicalInserts=30.
- Стартовый код:
```java
    // TODO: тема 26, задание 02
    // Map<String, Object> insertSqlReport(int n)
    // 1) Statistics st = em.unwrap(Session.class).getSessionFactory().getStatistics();
    //    st.clear();
    // 2) SqlCapture.start();
    // 3) tx: moveRepository.saveAll(n штук StockMove.of("T26-02", i));
    // 4) SqlCapture.stop();
    //    отчёт: rows / insertStatements / logicalInserts
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK02Test#oneStatementForThirtyBatchedInserts
```
- Критерий приёмки:
Тест проходит: в БД ровно 30 строк; в перехваченном SQL ровно ОДНО
выражение `insert into stock_moves` (30 строк легли в один
prepared statement — JDBC batch); статистика Hibernate отчиталась
о 30 логических вставках.
- Подсказка (не решение):
Счёт «сколько выражений» ведите по нормализованной строке:
`sql.replaceAll("\\s+", " ").toLowerCase()` и проверяйте, что она
начинается с `insert into stock_moves ` (со SPACE на конце —
иначе совпадёт и таблица `stock_moves_identity`). `st.clear()`
нужен ДО сохранения: статистика живёт на SessionFactory и
накапливается между вызовами.
