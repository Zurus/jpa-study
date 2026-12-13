# Кейс 36. Collection synchronization без проверки принадлежности

- Тема: Collection synchronization from DTO (тема 36)
- Difficulty: 6/10
- Сценарий: фронт присылает «желаемое» содержимое коллекции
  `Product.items` товара A (список `ProductItemDto`): свой элемент
  (обновить имя), чужой элемент товара B (id из DTO — обновлять НЕЛЬЗЯ:
  элемент не принадлежит синхронизируемому товару) и новый элемент
  (создать). Сейчас сервис применяет id из DTO без проверки
  принадлежности: «чужой» элемент товара B переименовывается чужим
  синхронизатором.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioProductItemsSyncService.java`)
  и исправь его, чтобы id из DTO применялся только к элементам,
  принадлежащим синхронизируемому товару. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioProductItemsSyncService.java`):

```java
for (ProductItemDto dto : dtos) {
    if (dto.id() != null) {
        ProductItem item = em.find(ProductItem.class, dto.id());
        if (item != null) {
            // Элемент обновляем по id из DTO.
            item.setName(dto.name());
        }
    } else {
        ProductItem item = new ProductItem();
        item.setName(dto.name());
        item.setProduct(product);
        product.getItems().add(item);
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE36Test#foreignItemIdIsNotAppliedToOtherProduct
```

- Критерий приёмки:
  - тест зелёный;
  - у товара B элемент остался `B-Y` (чужой id из DTO не применён);
  - у товара A элементы `A-X-2` (обновлён) и `A-NEW` (создан)
    (native-SELECT).
- Подсказка (не решение): id из DTO говорит, КАКОЙ элемент, но не
  говорит, ЧЕЙ он — проверь поле `product` у найденного элемента.
