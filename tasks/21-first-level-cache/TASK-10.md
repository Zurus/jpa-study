# Задание 10. Общая LAZY-категория двух товаров — один SELECT
- Тема: first-level cache
- Difficulty: 10/10
- Что нужно сделать:
Метод `ProductCacheService#readSharedCategoryName(Long idA, Long idB)`
(`@Transactional`) загружает два товара по id, почитает имя категории
(`getCategory().getName()`) у каждого и возвращает это имя. В данных
теста оба товара имеют одну и ту же категорию (она маппится
`@ManyToOne(fetch = LAZY)`).
- Стартовый код:
```java
// TODO: загрузить оба товара по id, почитать имя категории у каждого,
// вернуть имя (оно одно у обоих).
@Transactional
public String readSharedCategoryName(Long idA, Long idB) {
    // ...
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t21.TASK10Test#sharedLazyCategoryIsLoadedOnce
```
- Критерий приёмки:
Тест проходит: возвращено имя общей категории, а Hibernate Statistics
показывают ровно 3 SELECT (2 по товарам + 1 по категории): вторая
инициализация LAZY-ассоциации не дала нового SQL.
- Подсказка (не решение):
Identity map работает и для ассоциаций: когда первая инициализация
proxy категории положила инстанцию `Category` в PC, у второй сущности
того же продукта та же категория уже «есть» в кэше — Hibernate
разрешает proxy без дополнительного SELECT.
