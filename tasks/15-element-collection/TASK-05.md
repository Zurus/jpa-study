# Задание 05. Поиск продуктов по тегу (join по Set)

- Тема: Элементные коллекции (@ElementCollection)
- Difficulty: 5/10
- Что нужно сделать:
Добавить в `ProductElementCollectionService` метод:

Только точное совпадение тега (без «contains»). Неизвестный тег — пустой набор.
- Стартовый код:
```java
public Set<Long> findProductIdsByTag(String tag) {
    // TODO: вернуть id всех продуктов, у которых в Product.tags есть этот тег
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t15.TASK05Test#findProductIdsByTagReturnsOnlyMatching
```

- Критерий приёмки:
- возвращаются id ровно тех продуктов, чей `tags` содержит тег;
- продукт без тегов не возвращается ни по какому запросу;
- неизвестный тег — пустой `Set`.

- Подсказка (не решение):
JPQL/HQL: можно сделать `join` по элементной коллекции и сравнить её
элемент с параметром (аналог `join p.category` из темы 05, только
связываемая сторона — Set, а не ассоциация).
