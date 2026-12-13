# Кейс 13. Specification с null-фильтром

- Тема: Dynamic query и Specifications (тема 13)
- Difficulty: 3/10
- Сценарий: динамический фильтр каталога
  `ScenarioSpecFilterService.filter(namePrefix, categoryName)`.
  Контракт: аргумент null означает «не фильтровать по этому
  признаку». Сейчас `filter(null, null)` (весь каталог) и
  `filter("...", null)` возвращают пустой список: фильтр по
  категории с null-аргументом превращается в «категория равна null»,
  и товар без категории всегда выпадает из результата.
- Что нужно сделать: найди баг в
  `src/main/java/com/example/jpalab/service/ScenarioSpecFilterService.java`
  и исправь его, чтобы null-аргумент означал «фильтр не применяется».
  Тест менять нельзя.
- Стартовый код (дефектное состояние, фрагмент):

```java
Specification<Product> byCategory = (root, query, cb) -> {
    Join<Product, ?> join = root.join("category");
    Predicate predicate = cb.equal(join.get("name"), categoryName);
    return predicate;
};
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE13Test#nullArgumentMeansNoFilter
```

- Критерий приёмки:
  - тест зелёный;
  - `filter(null, null)` возвращает весь каталог (включая товар без
    категории);
  - `filter("T45-13-%", null)` не фильтрует по категории;
  - `filter(null, "T45-13-ALPHA")` возвращает только товары этой
    категории.
- Подсказка (не решение): сравни, как обработан null в
  `byName` (через `cb.conjunction()`); в `byCategory` null
  подставляется прямо в `cb.equal`. Посмотри, что делает
  `root.join("category")` с товарами, у которых категории нет.
