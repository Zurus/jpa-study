# Задание 10. Устаревшее значение: evict + перечитывание актуального
- Тема: second-level cache
- Difficulty: 10/10
- Что нужно сделать:
Добавьте в `BookCacheService` метод `Book resetToDatabaseState(Long id)`
(`@Transactional`): выгрузите запись книги из региона SLC
(`evictEntityData(Book.class, id)`) и загрузите её заново (`em.find`),
вернув сущность. Тест моделирует восстановление актуального значения
после внешнего (JDBC) изменения: кэш отдаёт устаревшую цену, затем
`resetToDatabaseState` читает реальную цену из БД, и следующее
чтение снова идёт в кэш.
- Стартовый код:
```java
// BookCacheService.java — TODO: добавить метод
@Transactional
public Book resetToDatabaseState(Long id) {
    // TODO: getCache().evictEntityData(Book.class, id);
    //       return em.find(Book.class, id);
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK10Test#evictAndReloadSeesExternalCommit
```
- Критерий приёмки:
Тест проходит: первый `findById` — 1 SELECT; внешний JDBC-UPDATE
меняет цену в БД; повторный `findById` — 0 SQL со СТАРОЙ ценой;
`resetToDatabaseState` — 1 SELECT с НОВОЙ ценой из БД; следующий
`findById` — 0 SQL с новой ценой (запись снова актуальна в кэше).
- Подсказка (не решение):
Это типовый паттерн «принудительного перечитывания» (cache-aside
evict+load): когда нужно гарантированно увидеть актуальное значение,
несмотря на возможное устаревание кэша. Сначала evict запись, затем
load — так и не отдаёте stale-данные, и сразу наполняете кэш
актуальной строкой.
