# Задание 03. clearAutomatically = true: PC очищен после bulk UPDATE

- Тема: Bulk operations и persistence context
- Difficulty: 3/10
- Что нужно сделать:
  1. Добавьте в `BulkPcProbeRepository` метод `updatePricesByCategoryCleared`
     (тот же JPQL, что у `updatePricesByCategory`, но
     `@Modifying(clearAutomatically = true)` — код в README темы).
  2. Добавьте в `BulkOperationsService` метод `clearAutomaticallyDetaches`.
  3. Реализуйте `clearAutomaticallyDetaches(catName)` — ОДНА транзакция:
     - создайте категорию `catName` с 1 товаром по цене 100;
     - `inst1 = em.find(Product, id)`;
     - `bulk.updatePricesByCategoryCleared(catId, 250)`;
     - после bulk: `em.contains(inst1)`; затем `inst2 = em.find(Product, id)`;
     - commit.
     - Верните `Object[]{inst1Price, inst2Price, sameInstance, containsInst1After}`
       (BigDecimal, BigDecimal, Boolean, Boolean).
  Тест перехватывает SQL вокруг вызова и проверяет: inst1Price == **100**,
  inst2Price == **250**, sameInstance == **false**,
  containsInst1After == **false**; bulk-UPDATE (`update products` с
  `category_id`) отработал; в БД после commit — 250.
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 03: одна tx — категория catName с 1 товаром
     * по цене 100; inst1 = em.find; bulk UPDATE c
     * clearAutomatically = true на 250; после bulk —
     * em.contains(inst1) и inst2 = em.find.
     * Вернуть Object[]{inst1Price, inst2Price, sameInstance, containsInst1After}.
     */
    public Object[] clearAutomaticallyDetaches(String catName) {
        // TODO: тема 33, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK03Test#clearAutomaticallyDetaches
```

- Критерий приёмки:
  - тест зелёный;
  - inst1 «зафиксировал» 100, а inst2 — 250;
  - `inst1 == inst2` — false (новая идентичность после очистки PC);
  - `em.contains(inst1)` после bulk — false.
- Подсказка (не решение):
  `clearAutomatically` — это `em.clear()` сразу после выполнения
  bulk: всё, что было в PC, становится detached, и следующий
  `em.find` вынужден идти в БД за актуальными данными.
