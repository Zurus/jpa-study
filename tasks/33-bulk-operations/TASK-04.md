# Задание 04. flushAutomatically = true: pending-изменения — до bulk

- Тема: Bulk operations и persistence context
- Difficulty: 4/10
- Что нужно сделать:
  1. Добавьте в `BulkPcProbeRepository` метод `updatePricesByCategoryFlushing`
     (тот же JPQL, что у `updatePricesByCategory`, но
     `@Modifying(flushAutomatically = true)` — код в README темы).
  2. Добавьте в `BulkOperationsService` метод `flushAutomaticallyMakesBulkWin`.
  3. Реализуйте `flushAutomaticallyMakesBulkWin(catName)` — ОДНА транзакция:
     - создайте категорию `catName` с 1 товаром по цене 100;
     - `p = em.find(Product, id)`;
     - `p.setPrice(150)` — managed-изменение **без** ручного `em.flush()`;
     - `bulk.updatePricesByCategoryFlushing(catId, 250)`;
     - commit.
     - Верните `Object[]{inMemoryPrice}` (BigDecimal) — цену `p`
       в момент возврата.
  Тест перехватывает SQL вокруг вызова и проверяет: inMemoryPrice ==
  **150**; в SQL ровно один построчный `update products` (с guard по
  `version` — это выгрузка dirty-изменения) и ровно один bulk-UPDATE
  (по `category_id`), причём **построчный стоит ПЕРЕД bulk-UPDATE** —
  pending-изменение выполнилось до bulk; в БД после commit — **250**
  (bulk переписал выгруженное dirty-изменение).
- Стартовый код (добавить в `BulkOperationsService`):

```java
    /**
     * Тема 33, задание 04: одна tx — категория catName с 1 товаром
     * по цене 100; p = em.find; p.setPrice(150) без flush;
     * bulk UPDATE c flushAutomatically = true на 250.
     * Вернуть Object[]{inMemoryPrice}.
     */
    public Object[] flushAutomaticallyMakesBulkWin(String catName) {
        // TODO: тема 33, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t33.TASK04Test#flushAutomaticallyMakesBulkWin
```

- Критерий приёмки:
  - тест зелёный;
  - в отчёте 150 (экземпляр ничего не знает ни о flush, ни о bulk);
  - в SQL построчный UPDATE (с `version`) строго раньше bulk-UPDATE
    (по `category_id`);
  - в БД после commit — 250: bulk отработал ПОСЛЕ flush и победил.
- Подсказка (не решение):
  `flushAutomatically` = «выгрузи PC в БД, а потом выполняй мой bulk».
  Поэтому dirty-изменение (150) успело попасть в БД, и bulk (250)
  просто перезаписал его. Заметьте: в памяти цена осталась 150 —
  flush не меняет managed-объекты, он лишь отправляет их состояние
  в БД. Факт стека: в этом стеке Hibernate и так auto-flush'ит
  JPQL bulk-запрос — флаг делает эту гарантию декларативной.
