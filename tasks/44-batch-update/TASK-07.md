# Задание 07. Очистка persistence context после bulk update (ручной em.clear())

- Тема: Batch update и массовые операции
- Difficulty: 7/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `Map<String, Object> clearAfterBulk(String prefix)` — смешанная
     транзакция «загрузил → bulk → работать дальше со свежими
     данными», где после bulk persistence context очищается ЯВНО:
     - в одной транзакции:
       1) загрузите партию JPQL-SELECT'ом
          `select p from Product p where p.name like :prefix order by p.id`;
       2) выполните bulk UPDATE `batchRepository.repriceBatch(prefix, 200.00)`
          (запомните число затронутых строк);
       3) зафиксируйте состояние DO clear: цена у первого загруженного
          товара в памяти и `em.contains(first)`;
       4) вызовите `em.clear()`;
       5) после clear: `em.contains(first)` и `em.find(Product.class,
          id первого товара)` — сопоставьте инстанс с прежним и
          прочитайте цену.
     - отчёт:
       - `bulkAffected` (Integer) — строки, переоприцованные bulk (3);
       - `stalePrice` (BigDecimal) — цена первого товара в памяти
          после bulk, до clear (100.00);
       - `managedBeforeClear` (Boolean) — `em.contains` до clear
          (true);
       - `managedAfterClear` (Boolean) — `em.contains` после clear
          (false);
       - `sameInstanceAfterFind` (Boolean) — `em.find` после clear
          вернул ту же инстанцию, что была до bulk (false);
       - `priceAfterClearAndFind` (BigDecimal) — цена из fresh-чтения
          после clear (200.00).
- Суть: bulk «портит» PC (в кэше старые значения); стандартная
  практика batch-потока — явный `em.clear()` после bulk, чтобы все
  последующие чтения в транзакции были свежими.
- Тест создаёт 3 товара `T44-07-P1..P3` (цена 100.00, остаток 1,
  ACTIVE), вызывает `clearAfterBulk("T44-07-%")` и проверяет отчёт
  (3, 100.00, true, false, false, 200.00); в БД все 3 товара по
  200.00; в SQL-логе: ровно 1 `update products` (bulk) и ровно 2
  SELECT'а по `products` (первоначальная загрузка + find после clear —
  без clear второго SELECT'а не было бы, find отдал бы кэш L1).
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 07: смешанная транзакция load → bulk → em.clear() →
     * свежие чтения. Отчёт: bulkAffected / stalePrice /
     * managedBeforeClear / managedAfterClear / sameInstanceAfterFind
     * / priceAfterClearAndFind.
     */
    public Map<String, Object> clearAfterBulk(String prefix) {
        // TODO: одна tx: JPQL-load партии, repriceBatch(..., 200.00),
        //       снять stalePrice/contains, em.clear(),
        //       contains + em.find, отчёт.
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK07Test#manualClearMakesFreshReadsAfterBulk
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: (3, 100.00, true, false, false, 200.00);
  - в БД все 3 товара партии по 200.00;
  - в SQL-логе вокруг вызова: 1 `update products` и ровно 2
    SELECT-выражения по `products`.
- Подсказка (не решение):
  `em.clear()` сбрасывает весь persistence context транзакции —
  после него любое `em.find` вынужденно уходит в БД (новый SELECT),
  и это видно в SQL-логе.
