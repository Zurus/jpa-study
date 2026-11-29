# Задание 07. Явный evict одной записи
- Тема: second-level cache
- Difficulty: 7/10
- Что нужно сделать:
Добавьте в `BookCacheService` метод `void evictBook(Long id)`
(`@Transactional`): выгрузите запись книги из региона SLC
(`evictEntityData(Book.class, id)`). Проверьте, что после evict
следующий `findById` идёт в БД (1 SQL) и кладёт запись обратно,
а следующий за ним `findById` снова без SQL.
- Стартовый код:
```java
// BookCacheService.java — TODO: добавить метод
// Подсказка: em.unwrap(Session.class).getSessionFactory().getCache()
// затем .evictEntityData(Book.class, id)
@Transactional
public void evictBook(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK07Test#evictSingleEntryForcesDbReload
```
- Критерий приёмки:
Тест проходит: запись закэширована (первый `findById` — 1 SELECT);
после `evictBook` следующий `findById` выполняет 1 SELECT (записи
нет, кладётся обратно), ещё следующий — 0 SQL.
- Подсказка (не решение):
evict — ручное удаление записи из региона. Это инструмент
синхронизации, когда вы знаете, что данные изменились мимо Hibernate
(см. TASK-04): выгрузили запись — следующее чтение пошло в БД.
