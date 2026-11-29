# Задание 02. Все формы загрузки дают одну инстанцию из PC
- Тема: first-level cache
- Difficulty: 2/10
- Что нужно сделать:
Метод `ProductCacheService#loadManagedById(Long id)` (`@Transactional`)
загружает товар по id как managed-сущность persistence context и
возвращает её.
- Стартовый код:
```java
// TODO: загрузить товар по id (em.find) и вернуть сущность.
@Transactional
public Product loadManagedById(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK02Test#loadByIdShortCircuitsButQueriesReuseInstance
```
- Критерий приёмки:
Тест проходит: повторный `em.find` в тесте не добавляет SQL (всё ещё
1 SELECT), а JPQL-запрос `select p from Product p where p.id = :id`
выполняет реальный SELECT (всего 2), но возвращает ту же инстанцию,
которую вернул ваш метод.
- Подсказка (не решение):
Короткозамыкание по identity map даёт только загрузка по id
(`em.find`). JPQL-запрос сущность SQL выполняет всегда, но Hibernate
маппит строку на инстанцию из PC, если она там уже есть, — поэтому
ссылки одинаковы, а счётчик SQL вырос.
