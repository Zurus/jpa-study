# Задание 05. Коллекция во втором уровне кэша
- Тема: second-level cache
- Difficulty: 5/10
- Что нужно сделать:
Включите кэширование коллекции: добавьте `@Cache(usage = ...)`
на поле `genres` в `Book` (тот же `@Cache`, что и на сущность).
Добавьте в `BookCacheService` метод `List<String> genresOf(Long id)`
(`@Transactional`): загрузите книгу (`em.find`) и верните её жанры
(отсортированным списком).
- Стартовый код:
```java
// Book.java — TODO: аннотация на поле коллекции
@Cache(usage = ...) // TODO: та же стратегия, что у сущности (см. TASK-01)
@ElementCollection(fetch = FetchType.LAZY)
@CollectionTable(name = "book_genres", joinColumns = @JoinColumn(name = "book_id"))
@Column(name = "genre")
private Set<String> genres = new LinkedHashSet<>();

// BookCacheService.java — TODO: добавить метод
@Transactional
public List<String> genresOf(Long id) {
    // TODO: em.find(Book.class, id) -> getGenres() -> отсортированный List
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK05Test#elementCollectionIsCachedAcrossTransactions
```
- Критерий приёмки:
Тест проходит: первый `genresOf` выполняет 2 SQL (1 SELECT сущности
+ 1 SELECT коллекции), повторный `genresOf` в другой транзакции —
0 SQL (и сущность, и коллекция взяты из SLC).
- Подсказка (не решение):
Коллекция кэшируется в своём регионе (имя — путь «Сущность.поле»).
Без `@Cache` на поле повторный доступ в новой транзакции загрузит
сущность из кэша, но коллекцию — новым SELECT'ом (1 SQL).
