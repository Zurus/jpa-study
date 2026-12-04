# Задание 06. Поиск продуктов по имени тега

- Тема: @ManyToMany
- Difficulty: 6/10
- Что нужно сделать:
Добавить метод в `com.example.jpalab.service.ProductTagService`:

Метод возвращает id всех продуктов, связанных с тегом, имя которого
равно `tagName` (точное совпадение). Продукты без тегов и теги с
другими именами в результат не попадают.
- Стартовый код:
```java
public Set<Long> findProductIdsByTagName(String tagName) {
    // TODO
}
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t16.TASK06Test#findProductIdsByTagNameReturnsOnlyLinked
```

- Критерий приёмки:

- для имени тега — ровно те продукты, что с ним связаны, каждый один раз;
- для имени, которого нет, — пустое множество;
- продукты без тегов никогда не попадают в результат.

- Подсказка (не решение):

Один JPQL-запрос: join от `Product` по `p.productTags` и фильтр по
`name` тега. `distinct` защищает от дублей при joins.
