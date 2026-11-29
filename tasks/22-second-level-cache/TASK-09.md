# Задание 09. Evict всего региона сущности
- Тема: second-level cache
- Difficulty: 9/10
- Что нужно сделать:
Добавьте в `BookCacheService` метод `void evictAllBookEntries()`
(`@Transactional`): выгрузите ВСЕ записи сущности `Book` из региона
(`evictEntityData(Book.class)`). Проверьте, что после выгрузки
`isBookCached` возвращает false для всех книг, а перечитывание двух
книг даёт 2 промаха региона.
- Стартовый код:
```java
// BookCacheService.java — TODO: добавить метод
// Подсказка: getCache().evictEntityData(Book.class)  (без id)
@Transactional
public void evictAllBookEntries() {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK09Test#evictWholeEntityRegion
```
- Критерий приёмки:
Тест проходит: две закэшированные книги; после `evictAllBookEntries`
`isBookCached` — false для обеих; повторная загрузка обеих — 2 SELECT,
статистика региона — 2 промаха (miss).
- Подсказка (не решение):
`evictEntityData(Class)` (без id) очищает весь регион сущности —
весь её кэш разом. Удобно при массовом внешнем изменении таблицы.
Не путайте с `evictAll()`, который сбрасывает ВСЕ регионы (и
коллекций, и query-кэша).
