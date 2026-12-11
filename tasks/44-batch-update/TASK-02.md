# Задание 02. Bulk update цен всей партии одним запросом

- Тема: Batch update и массовые операции
- Difficulty: 2/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `int repriceAll(String prefix, BigDecimal newPrice)` — массовое
     обновление цен партии:
     - в одной транзакции выполните bulk UPDATE из
       `ProductBatchRepository#repriceBatch(prefix, newPrice)`
       (контракт — в README);
     - верните число затронутых строк (возврат bulk-метода).
- Суть: переоприцовка всей партии — ОДНО JPQL-выражение на N строк:
  в SQL-логе должен быть ровно один `update products`, а не N
  построчных. Строки вне партии (другой префикс) не затрагиваются.
- Тест создаёт 4 товара партии `T44-02-P1..P4` (цены 10/20/30/40)
  и товар вне партии `T44-02X` (цена 1.00), вызывает
  `repriceAll("T44-02-%", 99.99)` и проверяет: возвращено 4; в БД
  все 4 товара партии по 99.99, товар вне партии по-прежнему 1.00;
  в SQL-логе ровно 1 выражение `update products`.
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 02: переоприцевать всю партию одним bulk UPDATE.
     */
    public int repriceAll(String prefix, BigDecimal newPrice) {
        // TODO: одна транзакция: batchRepository.repriceBatch(...);
        //       вернуть число затронутых строк.
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK02Test#bulkUpdateChangesWholeBatchInOneStatement
```

- Критерий приёмки:
  - тест зелёный;
  - `repriceAll("T44-02-%", 99.99)` → 4;
  - в БД: 4 строки партии по 99.99, `T44-02X` = 1.00 (не тронут);
  - в SQL-логе вокруг вызова ровно 1 `update products`.
- Подсказка (не решение):
  bulk-метод репозитория возвращает число затронутых строк — это
  и есть результат batch-операции, отдельного подсчёта не нужно.
