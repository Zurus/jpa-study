# Задание 01. Первая keyset-страница

- Тема: Keyset pagination
- Difficulty: 1/10
- Что нужно сделать: создать сервис `com.example.jpalab.service.KeysetPaginationService`
  (`@Service`, бин `keysetPaginationService`, поля — `@PersistenceContext EntityManager`
  и `TransactionTemplate`) и добавить метод
  `List<Long> firstPageIds(String categoryName, int size)` — id первых `size` товаров
  категории `categoryName` по ВОЗРАСТАЮЩЕМУ id. Один SELECT: ORDER BY по уникальному
  ключу (первичный ключ — «уникальный ключ» keyset-пагинации) + LIMIT. Без OFFSET,
  без count-запроса. Метод выполняется в своей транзакции.
- Стартовый код:
```java
    /**
     * Тема 35, задание 01: первая keyset-страница — id первых `size`
     * товаров категории по возрастанию id, один SELECT (ORDER BY id + LIMIT).
     */
    public List<Long> firstPageIds(String categoryName, int size) {
        // TODO: тема 35, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t35.TASK01Test#firstPage
```
- Критерий приёмки:
  - метод возвращает id первых `size` товаров в порядке возрастания id;
  - ровно один SELECT; в SQL есть `ORDER BY` и нет `OFFSET`.
- Подсказка (не решение): для первой страницы курсор не нужен — фильтр по
  имени категории, сортировка по возрастанию id и ровно `size` первых строк
  через `setMaxResults`.
