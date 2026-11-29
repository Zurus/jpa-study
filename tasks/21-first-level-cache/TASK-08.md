# Задание 08. em.clear() как способ увидеть внешнее изменение
- Тема: first-level cache
- Difficulty: 8/10
- Что нужно сделать:
Метод `ProductCacheService#clearAndReload(Long id)` (`@Transactional`)
выполняет `em.clear()`, загружает товар по id и возвращает сущность.
Начальное (устаревшее) состояние теста строит метод задания 07
`rereadInSameContext`, затем тест выполняет внешний commit
(JdbcTemplate).
- Стартовый код:
```java
// TODO: em.clear() -> find по id -> вернуть сущность.
@Transactional
public Product clearAndReload(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK08Test#clearAndReloadSeesExternalCommit
```
- Критерий приёмки:
Тест проходит: после внешнего commit вызов вашего метода возвращает
НОВУЮ инстанцию (`isNotSameAs` по сравнению с первой загрузкой), с
НОВЫМ значением из БД, выполнив ровно 1 SELECT.
- Подсказка (не решение):
Чтобы долго открытая транзакция увидела внешнее изменение, нужно
выгнать устаревшую инстанцию из identity map: `em.clear()` делает
это разом (все сущности), после чего find по id снова читает строку
из БД.
