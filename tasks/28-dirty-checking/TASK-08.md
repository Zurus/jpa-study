# Задание 08. UPDATE дают только dirty-сущности

- Тема: Dirty checking и snapshot
- Difficulty: 8/10
- Что нужно сделать:
  Добавьте в `DirtyCheckingService` метод
  `int changePrices(List<Long> productIds, BigDecimal newPrice)`.
  Поведение: в ОДНОЙ транзакции для каждого id из `productIds`
  загрузите товар `em.find(Product.class, id)` и измените `price`
  сеттером на `newPrice`; commit. Возвращайте количество изменённых
  товаров.
  Тест создаёт ТРИ товара (цены 10.00 / 20.00 / 30.00), передаёт в
  метод id первых и третьего (второй не меняется) и проверяет: в
  перехваченном SQL ровно ДВА UPDATE по `products` — по одному на
  каждую dirty-сущность, загруженный, но не тронутый товар UPDATE
  не даёт, и что в БД изменились цены только переданных товаров.
- Стартовый код:

```java
// DirtyCheckingService.java (метод добавляется к заданию 01)
    /**
     * Тема 28, задание 08: одна транзакция — для каждого id из
     * productIds: em.find + сеттер price; commit; возврат числа
     * изменённых товаров.
     */
    public int changePrices(List<Long> productIds, BigDecimal newPrice) {
        // TODO: тема 28, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t28.TASK08Test#onlyDirtyEntitiesProduceUpdates
```

- Критерий приёмки:
  - тест зелёный;
  - метод возвращает 2;
  - в перехваченном SQL ровно два UPDATE `products` (2 dirty из 3
    загруженных);
  - в БД новые цены у двух переданных товаров, у третьего цена не
    изменилась.
- Подсказка (не решение):
  snapshot и сравнение «текущее vs snapshot» — сущностные:
  загрузка товара сама по себе ничего не ставит в очередь, UPDATE
  появляется только там, где сравнение нашла реальную разницу.
