# Задание 04. Внешний JDBC-UPDATE не виден SLC
- Тема: second-level cache
- Difficulty: 4/10
- Что нужно сделать:
Добавьте в `BookCacheService` метод `boolean isBookCached(Long id)`
(`@Transactional`), возвращающий, есть ли запись книги в регионе
SLC (`containsEntity`). Тест проверяет устаревание: изменение цены
через JDBC (JdbcTemplate, autocommit) НЕ инвалидирует второй уровень —
повторный `findById` отдаёт старое значение без SQL, а запись в
регионе остаётся.
- Стартовый код:
```java
// BookCacheService.java — TODO: добавить метод
// Подсказка: em.unwrap(Session.class).getSessionFactory().getCache()
// затем .containsEntity(Book.class, id)
@Transactional
public boolean isBookCached(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK04Test#externalJdbcChangeIsNotVisibleThroughCache
```
- Критерий приёмки:
Тест проходит: после внешнего JDBC-UPDATE `findById` в новой
транзакции выполняет 0 SQL и возвращает СТАРОЕ (кешированное)
значение; `isBookCached` — true; в самой БД уже новое значение.
- Подсказка (не решение):
Второй уровень инвалидируется только операциями Hibernate (UPDATE/
DELETE) или явным evict. Изменения, сделанные мимо Hibernate
(другое приложение, миграция, прямой JDBC), кэшу неизвестны — это
главная опасность SLC и причина, зачем нужны стратегии конкурентности.
