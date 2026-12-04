# Задание 04. Двунаправленный разрыв: обе стороны пусты

- Тема: @ManyToMany
- Difficulty: 4/10
- Что нужно сделать:
Добавить метод в `com.example.jpalab.service.ProductTagService`:

Метод полностью разрывает связь: в том же persistence context обе
коллекции пусты (`Product.productTags` и `Tag.products`), строка в
`product_tag_link` удалена.
- Стартовый код:
```java
public void unlinkBothSides(Long productId, Tag tag) {
    // TODO
}
```
- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t16.TASK04Test#unlinkBothSidesEmptyFromBothDirections
```

- Критерий приёмки:

- строки `(product_id, tag_id)` в `product_tag_link` нет;
- в том же persistence context `p.getProductTags()` не содержит тег;
- в том же persistence context `t.getProducts()` не содержит продукт;
- после `clear()` обе стороны пусты.

- Подсказка (не решение):

Зеркальная задача TASK-03: удалите элемент и из владельца, и из
обратной стороны. Удаление только из владельца уберёт строку из БД, но
в памяти останется «висячая» ссылка.
