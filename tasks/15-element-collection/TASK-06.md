# Задание 06. Поиск продуктов по паре Map (KEY/VALUE)

- Тема: Элементные коллекции (@ElementCollection)
- Difficulty: 6/10
- Что нужно сделать:
Добавить в `ProductElementCollectionService` метод:

Совпадает только точная пара: ключ без нужного значения (и наоборот)
не подходит. Неизвестная пара — пустой набор.
- Стартовый код:
```java
public Set<Long> findProductIdsByAttribute(String key, String value) {
    // TODO: вернуть id всех продуктов, у которых Product.attributes содержит
    //      ИМЕННО эту пару (ключ == key И значение == value)
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t15.TASK06Test#findProductIdsByAttributeKeyAndValue
```

- Критерий приёмки:
- возвращаются id ровно тех продуктов, у которых есть пара `key -> value`;
- «ключ совпал, но значение другое» — не возвращается;
- неизвестная пара — пустой `Set`.

- Подсказка (не решение):
Путь `a.key`/`a.value` по элементной Map в Hibernate 6 недоступен;
ключ и значение элемента Map извлекаются функциями
`KEY(a)` и `VALUE(a)` (HQL Hibernate 6) после `join p.attributes a`.
