# Задание 06. em.refresh(): значение из БД перезаписывает dirty-состояние
- Тема: first-level cache
- Difficulty: 6/10
- Что нужно сделать:
Метод `ProductCacheService#refreshAfterChange(Long id)`
(`@Transactional`) загружает товар по id, увеличивает его цену на 100
(любое изменение), выполняет `em.refresh(сущность)` и возвращает её.
- Стартовый код:
```java
// TODO: find -> price = price + 100 -> em.refresh(entity) -> вернуть.
@Transactional
public Product refreshAfterChange(Long id) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK06Test#refreshOverwritesContextValueWithDatabaseState
```
- Критерий приёмки:
Тест проходит: всего 2 SELECT (загрузка + refresh), UPDATE не
выполнялся, цена возвращённой сущности — исходная (refresh отбросил
изменение), и после commit в таблице тоже исходная цена.
- Подсказка (не решение):
`em.refresh(entity)` выполняет SELECT по id и перезаписывает поля
сущности значением из БД. Dirty-состояние при этом сбрасывается —
Hibernate больше не считает сущность изменённой, и UPDATE по ней не
будет сгенерирован.
