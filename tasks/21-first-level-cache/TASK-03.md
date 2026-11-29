# Задание 03. Изменённая managed-сущность живёт в PC до flush
- Тема: first-level cache
- Difficulty: 3/10
- Что нужно сделать:
Метод `ProductCacheService#changePriceInContext(Long id, BigDecimal newPrice)`
(`@Transactional`) загружает товар по id, изменяет его цену на
`newPrice` и возвращает сущность. Изменение должно «жить» в
контексте, а не в БД, до commit (flush внутри метода не требуется).
- Стартовый код:
```java
// TODO: загрузить товар, изменить цену, вернуть сущность (без flush).
@Transactional
public Product changePriceInContext(Long id, BigDecimal newPrice) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK03Test#dirtyEntityIsLiveInContextBeforeFlush
```
- Критерий приёмки:
Тест проходит: повторный `em.find` в той же транзакции возвращает ту
же инстанцию с новой ценой и не выполняет SQL (0 prepare statements);
«внешнее» чтение той же строки через JdbcTemplate (другое соединение
пула) ДО commit показывает старую цену, а после commit — новую.
- Подсказка (не решение):
Dirty checking живёт в persistence context: пока транзакция не
закоммичена, UPDATE не записан в БД, и другое соединение (READ
COMMITTED) видит старое значение. Зато любой find по id в той же
транзакции видит изменённую инстанцию — из кэша, без SQL.
