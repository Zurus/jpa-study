# Задание 03. IDENTITY: батчинг вставок невозможен
- Тема: JDBC batching и saveAll()
- Difficulty: 3/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод
`int saveIdentityMoves(int n)`. В одной транзакции
(`TransactionTemplate`) сохраните через `saveAll` n движений
`StockMoveIdentity.of("T26-03", i)` и верните число сохранённых
строк. Тест запускается в контексте с
`spring.jpa.properties.hibernate.jdbc.batch_size=10` (батчинг
включён!), перехватывает SQL вокруг вызова и проверяет, что
IDENTITY-вставки, не собравшиеся в батч: 20 строк = 20 отдельных
выражений `insert into stock_moves_identity`.
- Стартовый код:
```java
    // TODO: тема 26, задание 03
    // int saveIdentityMoves(int n)
    // одна транзакция: saveAll n штук StockMoveIdentity.of("T26-03", i),
    // вернуть n. Контекст теста уже включает batch_size=10 —
    // но IDENTITY не даёт отложить INSERT
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK03Test#identityInsertsAreNeverBatched
```
- Критерий приёмки:
Тест проходит: в БД ровно 20 строк; в перехваченном SQL ровно 20
выражений `insert into stock_moves_identity` — по одному на строку,
несмотря на включённый batch_size=10 и @BatchSize на сущности.
- Подсказка (не решение):
IDENTITY — единственный тип генерации, при котором INSERT нельзя
отложить: Hibernate обязан выполнить его немедленно, чтобы получить
сгенерированный id (он может понадобиться FK-ссылкам в той же
транзакции). Поэтому батчинг вставок для IDENTITY невозможен —
батчатся только UPDATE и DELETE таких сущностей.
