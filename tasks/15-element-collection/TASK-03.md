# Задание 03. Запись пары в Map-коллекцию

- Тема: Элементные коллекции (@ElementCollection)
- Difficulty: 3/10
- Что нужно сделать:
Добавить в `ProductElementCollectionService` метод:

Пара попадает в таблицу `product_attributes` как строка
(`attr_key` = ключ, `attr_value` = значение).
Повторная запись того же ключа ЗАМЕНЯЕТ значение, а не дублирует строку.
- Стартовый код:
```java
public void setAttribute(Long productId, String key, String value) {
    // TODO: загрузить продукт по id и записать пару (key, value) в Product.attributes
}
```
- Тест для проверки:
```bash
mvn -Dtest=com.example.jpalab.tasks.t15.TASK03Test#setAttributeStoresKeyValue
```

- Критерий приёмки:
- новая пара появляется в `product_attributes` (ключ и значение по своим колонкам);
- разные ключи — разные строки;
- повторная запись того же ключа: строка одна, значение — новое.

- Подсказка (не решение):
Ключ Map хранится в отдельной колонке благодаря `@MapKeyColumn`
(см. маппинг поля `Product.attributes`). Операция над Map-ом — одна строка кода.
