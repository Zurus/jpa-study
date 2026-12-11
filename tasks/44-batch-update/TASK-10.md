# Задание 10. Ловушка: второй bulk по stale-данным PC — no-op

- Тема: Batch update и массовые операции
- Difficulty: 10/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `Map<String, Object> staleBatchTrap(String prefix)` — двухшаговый
     batch-конвейер, где второй шаг построен на данных, которые bulk
     уже сделал устаревшими:
     - в одной транзакции:
       1) загрузите партию JPQL-SELECT'ом
          `select p from Product p where p.name like :prefix order by p.id`;
       2) bulk #1: `batchRepository.repriceBatch(prefix, 200.00)` —
          запомните число затронутых строк;
       3) «проверка партии по памяти»: посчитайте, сколько из
          ЗАГРУЖЕННЫХ сущностей ещё имеет старую цену 100.00
          (bulk значения в инстансах не обновил — их и считаем);
       4) bulk #2 — «исправляющая» партия по «остаткам»:
          `batchRepository.touchOldPrices(prefix, 100.00)` —
          `stockQuantity = stockQuantity + 1` для строк, которые, по
          данным из шага 3, «ещё по старой цене»; запомните число
          затронутых строк;
       5) отчёт:
          - `bulk1Affected` (Integer) — строки, переоприцованные bulk
             #1 (5);
          - `staleInMemory` (Integer) — сколько загруженных сущностей
             «по-старому» (5);
          - `expectedByMemory` (Integer) — сколько строк, по данным
             из памяти, должен затронуть bulk #2 (5);
          - `bulk2Affected` (Integer) — сколько строк bulk #2
             затронул в БД НА САМОМ ДЕЛЕ (0);
          - `trapTriggered` (Boolean) — конвейер «чинил» то, чего в
             БД уже не существовало (true).
- Суть: bulk update НЕ обновляет managed entities — второй шаг
  конвейера, спланированный по данным из persistence context,
  нацеливает WHERE на состояние БД, которого больше нет: 0 затронутых
  строк, ни одного изменения остатков, ни одного исключения —
  «исправление» случилось только в памяти.
- Тест создаёт 5 товаров `T44-10-P1..P5` (цена 100.00, остаток 5,
  ACTIVE), вызывает `staleBatchTrap("T44-10-%")` и проверяет отчёт
  (5, 5, 5, 0, true); в БД: все 5 строк с ценой 200.00 и НЕМЕНЯЮЩИМСЯ
  остатками (сумма остатков = 25 — bulk #2 ничего не сделал); в
  SQL-логе вокруг вызова ровно 2 `update products`.
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 10: ловушка — второй bulk по данным из PC, которые
     * сделал stale первый bulk. Отчёт: bulk1Affected /
     * staleInMemory / expectedByMemory / bulk2Affected /
     * trapTriggered.
     */
    public Map<String, Object> staleBatchTrap(String prefix) {
        // TODO: одна tx: JPQL-load партии, bulk #1 (200.00),
        //       счёт «старых» по загруженным инстансам,
        //       bulk #2 (touchOldPrices по 100.00), отчёт.
        throw new UnsupportedOperationException("TASK-10");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK10Test#secondBulkBasedOnStalePcDoesNothing
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: (5, 5, 5, 0, true);
  - в БД: 5 строк партии с ценой 200.00, сумма остатков 25 (по 5 —
    bulk #2 не изменил ни одного остатка);
  - в SQL-логе вокруг вызова ровно 2 `update products`.
- Подсказка (не решение):
  «плановый» эффект bulk #2 считайте по инстансам из persistence
  context, а не по БД — именно расхождение «ожидалось 5 / на самом
  деле 0» и есть ловушка темы.
