# Задание 03. DELETE удаляет запись из SLC
- Тема: second-level cache
- Difficulty: 3/10
- Что нужно сделать:
Добавьте в `BookCacheService` метод `void deleteBook(Long id)`
(`@Transactional`): загрузите книгу (`em.find`) и удалите её
(`em.remove`). Проверьте, что после DELETE следующий `findById`
вынужден идти в БД (1 SELECT) и возвращает null — запись выгружена
из региона.
- Стартовый код:
```java
// BookCacheService.java — TODO: добавить метод
@Transactional
public void deleteBook(Long id) {
    // TODO: em.find + em.remove
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t22.TASK03Test#deleteRemovesCacheEntry
```
- Критерий приёмки:
Тест проходит: первый `findById` — 1 SELECT (запись в кэше), после
`deleteBook` (commit) повторный `findById` возвращает null и
выполняет 1 SELECT (запись из региона удалена, Hibernate читает БД).
- Подсказка (не решение):
При flush DELETE Hibernate удаляет запись сущности из региона,
поэтому следующий find не может взять её из кэша и идёт в БД.
Второй уровень не «помнит» удалённые строки.
