# Кейс 33. Bulk update и persistence context

- Тема: Bulk operations и persistence context (тема 33)
- Difficulty: 3/10
- Сценарий: акция — остаток партии поднимается bulk-обновлением
  (JPQL UPDATE одним запросом), а цена меняется «через» те же
  сущности, которые были загружены ДО bulk-обновления. Контракт: в БД
  должен остаться и результат bulk-обновления (10 + 5 = 15), и новая
  цена (10.00 × 1.10 = 11.00). Сейчас метод падает уже на создании
  запроса (для не-SELECT-запроса указан тип результата); а даже после
  этого исправления bulk-результат «перетирается»: flush управляемых
  сущностей пишет старое значение остатка из снапшота обратно в БД.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioBulkPromoService.java`)
  и исправь его, чтобы в БД оказались и результат bulk-обновления
  остатка, и изменение цены через сущности. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioBulkPromoService.java`):

```java
@Transactional
public void applyPromo(List<Long> productIds, int stockDelta, BigDecimal priceMultiplier) {
    // Предзагрузка товаров (дальше меняем цену «через» них).
    List<Product> products = productIds.stream()
            .map(id -> em.find(Product.class, id))
            .toList();

    // Быстрый путь: остаток всей партией одним bulk-обновлением.
    em.createQuery("update Product p set p.stockQuantity = p.stockQuantity + :delta where p.id in :ids", Product.class)
            .setParameter("delta", stockDelta)
            .setParameter("ids", productIds)
            .executeUpdate();

    // Цена — через уже управляемые сущности.
    for (Product product : products) {
        product.setPrice(product.getPrice().multiply(priceMultiplier));
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE33Test#bulkStockUpdateSurvivesManagedFlush
```

- Критерий приёмки:
  - тест зелёный;
  - в БД остаток обоих товаров = 15 (результат bulk-обновления не
    перетёрт flush'ем);
  - в БД цены = 11.00 и 22.00 (native-SELECT).
- Подсказка (не решение): bulk-обновление не проходит через
  persistence context — реши, что делать со снапшотами загруженных до
  него сущностей.
