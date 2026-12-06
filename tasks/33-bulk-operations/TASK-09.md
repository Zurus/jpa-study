# Задание 09. Bulk UPDATE и повторный доступ к коллекции: рассинхрон

- Тема: Bulk operations и persistence context
- Difficulty: 9/10
- Что нужно сделать:
  1. Добавьте в `BulkOperationsService` метод `collectionDesyncAfterBulk`.
  2. Реализуйте `collectionDesyncAfterBulk(catName)` — ОДНА транзакция:
     - **C1**: создайте категорию `catName + "-C1"` с 2 товарами по
       цене 100; загрузите категорию `em.find`; **инициализируйте**
       коллекцию `getProducts()` и посчитайте сумму цен в памяти
       (`inMemorySum`); `bulk.updatePricesByCategory(c1, 250)`;
       сумма цен **из БД** тем же `em` через JPQL
       (`select sum(p.price) from Product p where p.category.id = :id`)
       — `dbSum`;
     - **C2**: создайте категорию `catName + "-C2"` с 1 товаром по
       цене 100; загрузите категорию `em.find`, коллекцию **НЕ
       трогайте**; `bulk.updatePricesByCategory(c2, 250)`; теперь
       возьмите цену первого элемента коллекции
       (`unloadedFirstPrice`);
     - commit.
     - Верните `Object[]{inMemorySum, dbSum, unloadedFirstPrice}`
       (BigDecimal, BigDecimal, BigDecimal).
  Тест перехватывает SQL вокруг вызова и проверяет: inMemorySum ==
  **200** (инициализированная коллекция хранит старые managed-объекты
  — bulk их не обновил), dbSum == **500** (в БД bulk уже поставил 250),
  unloadedFirstPrice == **250** (неинициализированная коллекция после
  bulk делает новый SELECT — данные свежие); в SQL ровно два
  `update products` (по одному bulk на C1 и C2); в БД после commit:
  C1 — 2 товара по 250, C2 — 1 товар по 250.
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 09: одна tx. C1 (категория catName + "-C1",
     * 2 товара по 100): инициализировать коллекцию и посчитать сумму
     * в памяти; bulk UPDATE C1 на 250; сумма из БД (JPQL).
     * C2 (категория catName + "-C2", 1 товар по 100): коллекцию НЕ
     * инициализировать; bulk UPDATE C2 на 250; цена первого элемента
     * коллекции.
     * Вернуть Object[]{inMemorySum, dbSum, unloadedFirstPrice}.
     */
    public Object[] collectionDesyncAfterBulk(String catName) {
        // TODO: тема 33, задание 09
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK09Test#collectionDesyncAfterBulk
```

- Критерий приёмки:
  - тест зелёный;
  - inMemorySum == 200, dbSum == 500, unloadedFirstPrice == 250;
  - в SQL ровно два bulk-UPDATE (`update products` по `category_id`);
  - в БД: все товары обеих категорий по 250.
- Подсказка (не решение):
  у LAZY-коллекции два состояния: инициализированная (данные
  загружены, элементы — managed-объекты в PC — bulk их не видит
  и не обновляет) и неинициализированная (данных ещё нет — первый
  доступ после bulk делает свежий SELECT). Рассинхрон возможен
  только у первой.
