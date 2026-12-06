# Задание 01. Bulk UPDATE: изменение в БД одним запросом

- Тема: Bulk operations и persistence context
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте интерфейс `com.example.jpalab.repository.BulkPcProbeRepository`
     (наследует `JpaRepository<Product, Long>`) и добавьте в него метод
     `updatePricesByCategory` (полный код — в README темы, раздел
     «Контракт реализации»).
  2. Создайте `com.example.jpalab.service.BulkOperationsService`
     (`@Service`, бин `bulkOperationsService`; поля — `EntityManager`,
     `BulkPcProbeRepository`, `TransactionTemplate`) и добавьте метод
     `bulkUpdateChangesDb`.
  3. Реализуйте `bulkUpdateChangesDb(catName, n)`:
     - tx1: создайте категорию `catName` с `n` товарами
       (`<catName>-P1` …, цена 100, `stockQuantity = 1`) и commit;
     - tx2: `bulk.updatePricesByCategory(catId, 250)`; commit.
     - Верните `Object[]{rows}` (Integer) — число затронутых bulk-UPDATE строк.
  Тест перехватывает SQL вокруг вызова и проверяет: rows == **n**;
  в SQL ровно один `update products` (bulk по условию, а не N
  построчных) и он содержит `category_id`; в БД все `n` строк категории
  с ценой 250, строк с ценой 100 — 0.
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 01: tx1 — категория catName с n товарами по
     * цене 100; tx2 — bulk UPDATE цены категории на 250.
     * Вернуть Object[]{rows} (число затронутых строк).
     */
    public Object[] bulkUpdateChangesDb(String catName, int n) {
        // TODO: тема 33, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK01Test#bulkUpdateChangesDb
```

- Критерий приёмки:
  - тест зелёный;
  - rows == n (bulk вернул число затронутых строк);
  - в SQL ровно один `update products` — bulk по `category_id`;
  - в БД все товары категории с новой ценой 250.
- Подсказка (не решение):
  это «вход» в тему: сам bulk вы уже умеете (тема 09) — здесь
  он нужен, чтобы в следующих заданиях видеть, что происходит
  с persistence context после bulk-операции.
