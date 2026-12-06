# Задание 05. Bulk DELETE: удаление в БД одним запросом

- Тема: Bulk operations и persistence context
- Difficulty: 5/10
- Что нужно сделать:
  1. Добавьте в `BulkPcProbeRepository` метод `deleteProductsByCategory`
     (код в README темы).
  2. Добавьте в `BulkOperationsService` метод `bulkDeleteRemovesRows`.
  3. Реализуйте `bulkDeleteRemovesRows(catName, n)`:
     - tx1: создайте категорию `catName` с `n` товарами по цене 100
       и commit;
     - tx2: `bulk.deleteProductsByCategory(catId)`; commit.
     - Верните `Object[]{rows}` (Integer) — число удалённых строк.
  Тест перехватывает SQL вокруг вызова и проверяет: rows == **n**;
  в SQL ровно один `delete from products` (bulk по `category_id`),
  `delete from categories` — 0; в БД после commit: товаров категории —
  0, строка категории — 1 (bulk удаляет только свою таблицу).
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 05: tx1 — категория catName с n товарами по
     * цене 100; tx2 — bulk DELETE всех товаров категории.
     * Вернуть Object[]{rows} (число удалённых строк).
     */
    public Object[] bulkDeleteRemovesRows(String catName, int n) {
        // TODO: тема 33, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK05Test#bulkDeleteRemovesRows
```

- Критерий приёмки:
  - тест зелёный;
  - rows == n;
  - в SQL ровно один `delete from products` по `category_id`,
    построчных DELETE нет, `delete from categories` — 0;
  - в БД: 0 товаров категории, 1 строка категории.
- Подсказка (не решение):
  как и у bulk UPDATE, bulk DELETE — один SQL по условию. Обратите
  внимание на вторую часть проверки: категория не была удалена
  «по каскаду» — bulk-запрос не знает ни о каких FK.
