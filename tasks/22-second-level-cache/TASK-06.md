# Задание 06. Изменение коллекции инвалидирует запись SLC
- Тема: second-level cache
- Difficulty: 6/10
- Что нужно сделать:
Добавьте в `BookCacheService` метод `void addGenre(Long id, String genre)`
(`@Transactional`): загрузите книгу (`em.find`) и добавьте жанр в её
коллекцию `genres` (commit запишет изменение). Проверьте, что после
изменения коллекции следующее чтение перечитывает коллекцию из БД
(1 SQL), а сущность берёт из кэша.
- Стартовый код:
```java
// BookCacheService.java — TODO: добавить метод
@Transactional
public void addGenre(Long id, String genre) {
    // TODO: em.find(Book.class, id).getGenres().add(genre)
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK06Test#collectionChangeInvalidatesCacheEntry
```
- Критерий приёмки:
Тест проходит: после `addGenre` (commit) повторный `genresOf`
возвращает НОВОЕ содержимое коллекции (с добавленным жанром) и
выполняет ровно 1 SQL (коллекция перечитана из БД, сущность — из кэша).
- Подсказка (не решение):
Изменение элементов коллекции при flush инвалидирует запись коллекции
в её регионе, поэтому следующее чтение перечитывает коллекцию.
Сущность при этом не менялась и остаётся в кэше.
