# Задание 04. Удаление пары из Map-коллекции

- Тема: Элементные коллекции (@ElementCollection)
- Difficulty: 4/10
- Что нужно сделать:
Добавить в `ProductElementCollectionService` метод:

Исчезает ровно строка этого ключа; остальные пары не трогаются.
Удаление отсутствующего ключа — безопасный no-op.
- Стартовый код:
```java
public void removeAttribute(Long productId, String key) {
    // TODO: загрузить продукт по id и удалить пару из Product.attributes по ключу
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t15.TASK04Test#removeAttributeDeletesRowOnly
```

- Критерий приёмки:
- строка с удалённым ключом исчезает из `product_attributes`;
- остальные пары продукта остаются;
- удаление несуществующего ключа не ломает коллекцию и не бросает исключение.

- Подсказка (не решение):
Аналог задания 02, но для Map: удаление идёт по ключу.
