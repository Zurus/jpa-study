# Задание 08. Счётчик executeBatch(): собственный SessionFactory и ConnectionProvider
- Тема: JDBC batching и saveAll()
- Difficulty: 8/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод
`int countInsertBatches(int n, int batchSize)`. Метод сам собирает
и закрывает отдельный `SessionFactory` (НЕ Spring-контекст):
H2 in-memory под своим уникальным именем БД, драйвер `org.h2.Driver`,
`hibernate.hbm2ddl.auto=create-drop`, `hibernate.jdbc.batch_size=batchSize`,
единственная сущность — `StockMove`. В одну транзакцию
(`Session.beginTransaction() ... commit()`) persist-ите n штук
`StockMove.of("T26-08", i)`, сделайте `flush()`, закройте сессию
и фабрики; верните ЧИСЛО ВЫЗОВОВ `PreparedStatement.executeBatch()`
на уровне JDBC за всё время работы фабрики. Для этого зарегистрируйте
в `StandardServiceRegistryBuilder` собственный
`ConnectionProvider` (Hibernate 6.4: интерфейс
`org.hibernate.engine.jdbc.connections.spi.ConnectionProvider`,
регистрация — `.addService(ConnectionProvider.class, provider)`),
который оборачивает каждый `Connection` в `java.lang.reflect.Proxy`:
прокси перехватывает `prepareStatement(...)`, возвращает прокси
PreparedStatement, а у него считает вызовы `executeBatch()`.
Все прочие методы прокси делегируются оригиналу (включая
`createStatement` — по нему идёт DDL `create-drop`).
- Стартовый код:
```java
    // TODO: тема 26, задание 08
    // int countInsertBatches(int n, int batchSize)
    // StandardServiceRegistryBuilder:
    //   applySetting("hibernate.connection.url", "jdbc:h2:mem:<своё имя>;DB_CLOSE_DELAY=-1")
    //   applySetting("hibernate.connection.driver_class", "org.h2.Driver")
    //   applySetting("hibernate.hbm2ddl.auto", "create-drop")
    //   applySetting("hibernate.jdbc.batch_size", String.valueOf(batchSize))
    //   addService(ConnectionProvider.class, <ваш проксирующий провайдер>)
    // MetadataSources(registry).addAnnotatedClass(StockMove.class)
    //   -> buildMetadata().buildSessionFactory();
    // tx: persist n StockMove.of("T26-08", i); flush(); commit();
    // вернуть счётчик executeBatch
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK08Test#executeBatchCountMatchesCeilDivision
```
- Критерий приёмки:
Тест проходит: 25 INSERT при batch_size=10 → 3 executeBatch;
30 → 3; 11 → 2; 10 → 1; 25 при batch_size=5 → 5. То есть
счётчик возвращает ceil(n / batchSize) — число реально выполненных
JDBC-пакетов, а не логических вставок и не число SQL-выражений
из SqlCapture.
- Подсказка (не решение):
Посмотрите список методов интерфейса ConnectionProvider в 6.4:
помимо `getConnection()`/`closeConnection()`, он наследует
`Wrapped` — нужны `isUnwrappableAs(Class)` и `unwrap(Class)`,
а также `supportsAggressiveRelease()` (может просто вернуть false).
В прокси PreparedStatement увеличивайте счётчик именно в ветке
`method.getName().equals("executeBatch")`, а остальное передавайте
`method.invoke(target, args)`; `closeConnection` закрывайте
ОРИГИНАЛЬНУЮ, а не проксированную, Connection. Synchronity:
счётчик ставьте атомарным (AtomicLong), хотя здесь один поток.
