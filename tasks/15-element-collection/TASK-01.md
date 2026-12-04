# Задание 01. Добавление тега в Set-коллекцию

- Тема: Элементные коллекции (@ElementCollection)
- Difficulty: 1/10
- Что нужно сделать:
Добавить в `ProductElementCollectionService` метод:

Тег должен оказаться в таблице `product_tags` (одна строка на тег).
Повторное добавление того же тега дублировать строку не должно
(это Set — элементы уникальны).
- Стартовый код:
```java
public void addTag(Long productId, String tag) {
    // TODO: загрузить продукт по id и добавить тег в Set-коллекцию Product.tags
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t15.TASK01Test#addTagStoresRowAndIgnoresDuplicate
```

- Критерий приёмки:
- после вызова метода в `product_tags` появляется строка с этим тегом;
- разные теги — разные строки;
- повторное добавление одного тега строку не дублирует.

- Подсказка (не решение):
Загрузите owner через `EntityManager`, измените управляемую коллекцию
`Product.tags` и зафиксируйте состояние. Разберитесь, почему Hibernate
сам не создаёт дубль при повторном `add`.
