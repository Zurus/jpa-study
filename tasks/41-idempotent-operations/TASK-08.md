# Задание 08. Конкурентный upsert

- Тема: Идемпотентные операции БД
- Difficulty: 8/10
- Что нужно сделать:
  1. В сервисе `IdempotentOperationsService` добавьте метод
     `Map<String, Object> concurrentUpsertReport(String sku, String nameA, String priceA, String nameB, String priceB)`
     — два конкурентных upsert'а ОДНОГО ключа с РАЗНЫМИ payload'ами:
     - метод запускает два потока; каждый поток в СВОЕЙ транзакции
       выполняет upsert из задания 03 (get-or-check по `externalSku`,
       иначе INSERT, иначе UPDATE);
     - гонка на создании: оба потока могут одновременно увидеть
       «строки нет» и оба пойти в INSERT; UNIQUE-ограничение
       пропустит ровно ОДИН INSERT, второй — отклонит
       (`DataIntegrityViolationException` на границе `tx.execute`
       проигравшего — проверено экспериментально);
     - поток, чей INSERT отклонён, перехватывает исключение и
       ДОБИРАЕТ результат повторным чтением/повтором upsert в НОВОЙ
       транзакции (строка победителя уже видна) — поток завершается
       С РЕЗУЛЬТАТОМ, а не с исключением;
     - метод дожидается обоих потоков и читает финальное состояние
       в отдельной транзакции.
     - отчёт:
       - `succeededThreads` (Long) — сколько потоков завершилось с
         результатом (2);
       - `unhandledFailures` (Long) — сколько потоков умерло
         необработанным исключением (0);
       - `skuRowCount` (Long) — количество строк с ключом (1);
       - `finalName` (String) и `finalPrice` (BigDecimal) —
         согласованная пара из ОДНОГО payload'а (A или B).
- Стартовый код (добавить в `IdempotentOperationsService`):

```java
    /**
     * Задание 08: два потока конкурентно upsert'ят один ключ.
     * Отчёт: succeededThreads / unhandledFailures / skuRowCount (Long),
     * finalName (String), finalPrice (BigDecimal).
     */
    public Map<String, Object> concurrentUpsertReport(String sku,
                                                      String nameA, String priceA,
                                                      String nameB, String priceB) {
        // TODO: два потока (ExecutorService), у каждого своя транзакция
        //       (TransactionTemplate потокобезопасен); catch
        //       DataIntegrityViolationException -> повтор в новой tx;
        //       join; свежее чтение; отчёт.
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t41.TASK08Test#concurrentUpsertLeavesExactlyOneRow
```

- Критерий приёмки:
  - тест зелёный;
  - `concurrentUpsertReport("T41-08-sku", "T41-08-a", "11.00", "T41-08-b", "22.00")`
    → `succeededThreads = 2`, `unhandledFailures = 0`, `skuRowCount = 1`;
  - `finalName`/`finalPrice` — согласованная пара: либо
    `("T41-08-a", 11.00)`, либо `("T41-08-b", 22.00)` (кто «победил» —
    недетерминировано, пара — всегда из одного payload'а);
  - в БД (native-SELECT) ровно одна строка с ключом.
- Почему итог детерминирован (а «кто успел» — нет):
  - UNIQUE-ограничение пропускает ровно один INSERT на ключ: проигравший
    блокируется до коммита победителя и затем отклонён — дубля быть не
    может;
  - финальное состояние — payload победителя либо payload проигравшего,
    применившего update после перехвата; в любом случае — согласованная
    пара одного из двух payload'ов и одна строка;
  - проверено экспериментально: 10 прогонов — каждый раз ровно 1 строка
    и ровно один поток перехватывал `DataIntegrityViolationException`.
- Границы темы:
  - тема 39/07 — гонка по одному idempotency-ключу разрешалась
    версионным конфликтом (UPDATE существующей строки) + replay
    результата из `idempotency_records`; здесь гонка на СОЗДАНИИ —
    проигравший отклонён UNIQUE-ограничением (INSERT), replay не нужен:
    победитель уже в БД;
  - тема 40 — гонка на строковой блокировке (PESSIMISTIC_WRITE
    сериализует потоки); здесь блокировки НЕТ — защита именно
    уникальным ограничением.
- Подсказка (не решение):
  - тест потоков НЕ запускает — потоки живут внутри вашего метода;
  - `TransactionTemplate` потокобезопасен: каждая `execute` открывает
    транзакцию на текущем потоке;
  - перехватывайте исключение НАВНЕШНЕ `tx.execute` проигравшего потока
    и повторяйте операцию в новой транзакции (get-or-check теперь
    увидит строку победителя);
  - финальные `finalName`/`finalPrice` берите свежим чтением ПОСЛЕ
    завершения обоих потоков, а не из переменных потоков.
