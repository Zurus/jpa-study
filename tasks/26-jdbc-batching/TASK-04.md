# Задание 04. Dirty-UPDATE managed-сущностей батчатся
- Тема: JDBC batching и saveAll()
- Difficulty: 4/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод
`int bumpMoves(String symbol)`. В одной транзакции
(`TransactionTemplate`) загрузите все движения с данным symbol
(`moveRepository.findBySymbol(symbol)`), у каждого увеличьте `delta`
на 1 (сеттером, по managed-объекту — без `save()`) и верните число
обновлённых строк. Тест предварительно сохранит 20 движений
с symbol `T26-04`, запустится в контексте с
`spring.jpa.properties.hibernate.jdbc.batch_size=10` и проверит:
20 dirty-UPDATE ушли в БД ОДНИМ SQL-выражением
`update stock_moves ...`, а в БД у всех 20 строк delta увеличен.
- Стартовый код:
```java
    // TODO: тема 26, задание 04
    // int bumpMoves(String symbol)
    // одна транзакция: findBySymbol, у каждого delta = delta + 1,
    // вернуть количество обновлённых
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK04Test#managedUpdatesAreBatched
```
- Критерий приёмки:
Тест проходит: метод вернул 20; в перехваченном SQL ровно ОДНО
выражение `update stock_moves` (20 dirty-обновлений сложились
в один prepared statement); в БД у всех 20 строк symbol `T26-04`
delta увеличен на 1.
- Подсказка (не решение):
Dirty-UPDATE не отличаются от INSERT тем, что отправляются «по
одному»: при flush Hibernate копит UPDATE managed-сущностей
в тот же prepared statement и шлёт пачками через executeBatch.
Важно обновлять managed-объекты сеттером — `em.find`/загрузишь,
поменяешь, а commit сам сгенерирует UPDATE.
