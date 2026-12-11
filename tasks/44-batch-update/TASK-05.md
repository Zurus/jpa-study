# Задание 05. Bulk delete с условием: purge мёртвых товаров

- Тема: Batch update и массовые операции
- Difficulty: 5/10
- Что нужно сделать:
  1. В сервисе `ProductBatchService` реализуйте метод
     `int purgeOutOfStock(String prefix)` — массовая очистка
     «мёртвых» строк партии:
     - в одной транзакции выполните bulk DELETE из
       `ProductBatchRepository#purgeOutOfStock(prefix)` (контракт —
       в README: остаток 0 И статус INACTIVE либо DISCONTINUED);
     - верните число удалённых строк.
- Суть: составное условие DELETE защищает живые строки: ACTIVE-товар
  с нулевым остатком остаётся (возможно, поставка в пути), товар с
  ненулевым остатком остаётся, и строка с `status = NULL` не попадает
  в `IN`-список статусов.
- Тест создаёт 5 товаров `T44-05-P1..P5`: (остаток 0, INACTIVE),
  (0, DISCONTINUED), (0, ACTIVE), (4, INACTIVE), (0, status NULL),
  вызывает `purgeOutOfStock("T44-05-%")` и проверяет: возвращено 2
  (P1, P2); в БД остались ровно P3, P4, P5; в SQL-логе ровно 1
  выражение `delete from products`.
- Стартовый код (добавить в `ProductBatchService`):

```java
    /**
     * Задание 05: bulk delete «мёртвых» строк (нет остатка и
     * статус неактивный/списанный).
     */
    public int purgeOutOfStock(String prefix) {
        // TODO: одна транзакция:
        //       batchRepository.purgeOutOfStock(prefix);
        //       вернуть число удалённых строк.
        throw new UnsupportedOperationException("TASK-05");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK05Test#conditionalBulkDeletePurgesOnlyDeadRows
```

- Критерий приёмки:
  - тест зелёный;
  - `purgeOutOfStock("T44-05-%")` → 2;
  - в БД остались ровно P3 (0, ACTIVE), P4 (4, INACTIVE), P5
    (0, status NULL);
  - в SQL-логе вокруг вызова ровно 1 `delete from products`.
- Подсказка (не решение):
  `NULL` не входит ни в одно `IN`-список и не равен ни одному
  статусу — это и есть поведение, которое фиксирует тест.
