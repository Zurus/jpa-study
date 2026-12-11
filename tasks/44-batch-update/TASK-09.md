# Задание 09. Bulk update и Auditing: аудиторский след слеп к bulk

- Тема: Batch update и массовые операции
- Difficulty: 9/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `Map<String, Object> auditingAfterBulk(String prefix)` — аудит
     аудиторской колонки `updated_at` после batch-операций:
     - tx#1: native-SELECT'ом прочитайте `updated_at` всех строк
       партии (`order by id`) ДО bulk; выполните bulk UPDATE
       `batchRepository.repriceBatch(prefix, 200.00)`; native-SELECT'ом
       перечитайте `updated_at` и посчитайте, у скольких строк
       значение изменилось;
     - tx#2: СВЕЖАЯ загрузка первого товара партии (по id) через
       `productRepository.findById`, `setStockQuantity(2)`,
       `productRepository.save(...)` — построчное контрольное
       обновление;
     - tx#3: native-SELECT'ом сравните `updated_at` этой строки со
       значением до bulk.
     - отчёт:
       - `bulkAffected` (Integer) — строки, затронутые bulk (4);
       - `rowsWithChangedUpdatedAtAfterBulk` (Integer) — строки с
         изменившимся `updated_at` после bulk (0);
       - `perRowUpdated` (Integer) — число построчных обновлений (1);
       - `rowsWithChangedUpdatedAtAfterPerRow` (Integer) — строки с
         изменившимся `updated_at` после построчного обновления (1);
       - `auditBlindToBulk` (Boolean) — bulk изменил данные, но не
         аудит (true).
- Суть: `@LastModifiedDate` двигает Hibernate только в SQL, который
  генерирует САМ (post-update слушатель); bulk-SQL мимо слушателей —
  N строк изменились, и ни одна не получила аудиторской пометки.
  Построчное обновление ту же «аудит» — контраст фиксируется на
  одной партии.
- Тест создаёт 4 товара `T44-09-P1..P4` (цена 100.00, остаток 1,
  ACTIVE), до вызова снимает через JdbcTemplate значения `updated_at`
  всех строк, вызывает `auditingAfterBulk("T44-09-%")` и проверяет
  отчёт (4, 0, 1, 1, true); в БД: у 3 «не построчных» строк
  `updated_at` НЕ изменилось (ровно те значения, что до вызова), у
  построчной (первая по id) изменилось.
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 09: bulk и Auditing на партии. Отчёт: bulkAffected /
     * rowsWithChangedUpdatedAtAfterBulk / perRowUpdated /
     * rowsWithChangedUpdatedAtAfterPerRow / auditBlindToBulk.
     */
    public Map<String, Object> auditingAfterBulk(String prefix) {
        // TODO: tx#1: native updated_at (до), repriceBatch(..., 200.00),
        //       native updated_at (после), дельта; tx#2: свежий
        //       findById + setStockQuantity(2) + save; tx#3: native
        //       updated_at построчной строки; отчёт.
        throw new UnsupportedOperationException("TASK-09");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK09Test#bulkUpdateBypassesAuditingListeners
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: (4, 0, 1, 1, true);
  - в БД: `updated_at` трёх не-построчных строк тождественно
    значениям ДО вызова; у построчной (первой по id) строки
    `updated_at` изменилось.
- Подсказка (не решение):
  сравнение «до/после» делайте значениями из БД (native-SELECT), а не
  из сущностей — `Product.updatedAt` в PC после bulk устарел (задание
  10 темы — об этом).
