# Задание 05. @Version не отменяет батчинг UPDATE (Hibernate 6)
- Тема: JDBC batching и saveAll()
- Difficulty: 5/10
- Что нужно сделать:
Добавьте в `JdbcBatchingService` метод
`int bumpVersionedProducts(int n)`. В одной транзакции
(`TransactionTemplate`) загрузите ВСЕ товары (`productRepository.findAll()`)
— в таблице их ровно n — у каждого увеличьте `price` на 1
(`BigDecimal.ONE`, сеттером) и верните число обновлённых товаров.
Тест запустится в контексте с
`spring.jpa.properties.hibernate.jdbc.batch_size=10` и проверит,
что 20 версионных UPDATE (сущность `Product` имеет `@Version`)
ушли в БД ОДНИМ SQL-выражением `update products ...`, а версии
в БД выросли с 0 до 1. Это развенчивает старый миф: «версионные
UPDATE не батчатся» — в Hibernate 6 они батчатся по умолчанию.
- Стартовый код:
```java
    // TODO: тема 26, задание 05
    // int bumpVersionedProducts(int n)
    // одна транзакция: findAll, у каждого price = price + BigDecimal.ONE,
    // вернуть количество обновлённых (в таблице ровно n товаров)
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t26.TASK05Test#versionedUpdatesAreBatchedToo
```
- Критерий приёмки:
Тест проходит: метод вернул 20; в перехваченном SQL ровно ОДНО
выражение `update products` (версионные UPDATE тоже лежат в одном
prepared statement); в БД у всех 20 товаров цена увеличена на 1
и version равен 1.
- Подсказка (не решение):
UPDATE с версией выглядит как `update products set ... where id=?
and version=?` — WHERE стал строже, но это не мешает Hibernate
копить такие UPDATE в батч: параметры (включая версию) просто
разные у каждой строки. Проверьте в перехваченном SQL, что
`and version` на месте — батч не «съел» оптимистическую блокировку.
