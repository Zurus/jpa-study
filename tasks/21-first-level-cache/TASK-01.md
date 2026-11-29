# Задание 01. Повторный findById в одной транзакции — hit по identity map
- Тема: first-level cache
- Difficulty: 1/10
- Что нужно сделать:
Создайте сервис `com.example.jpalab.service.ProductCacheService`
(`@Service`, `@PersistenceContext EntityManager`). Метод
`loadProductTwice(Long id)` в одной транзакции (`@Transactional`)
два раза загружает товар по id и возвращает сущность.
- Стартовый код:
```java
// TODO: загрузить товар по id ДВАЖДЫ (em.find) и вернуть сущность.
// Повторная загрузка не должна выполнять новый SELECT.
@Transactional
public Product loadProductTwice(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK01Test#secondFindByIdInSameTransactionHitsIdentityMap
```
- Критерий приёмки:
Тест проходит: два вызова метода в одной транзакции возвращают ОДНУ
и ту же инстанцию (`isSameAs`), а Hibernate Statistics показывают
ровно 1 SELECT на все 4 загрузки по id.
- Подсказка (не решение):
Persistence context — это identity map: `em.find(Product.class, id)`
сначала смотрит в кэш по id, и SQL выполняется только если сущность
ещё не загружена в текущей транзакции.
