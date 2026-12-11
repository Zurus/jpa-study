# Задание 06. Пометка события как обработанного

- Тема: Transactional outbox
- Difficulty: 6/10
- Что нужно сделать:
  1. В сервисе `OutboxService` добавьте метод
     `Map<String, Object> markProcessedReport(Long outboxId)`
     — стандартный шаг обработчика для БД-локального эффекта:
     эффект и пометка — АТОМАРНО, в одной транзакции:
     - загрузить строку outbox (фиксируете её статус ДО обработки);
     - в ОДНОЙ транзакции: вставить строку в журнал `OperationLog`
       (`productId` = `aggregate_id` события, `kind` =
       `"OUTBOX_ORDER_CREATED"`, `amount` = 1) И пометить строку
       (`status` = `"PROCESSED"`, `processedAt` = сейчас) и
       сохранить;
     - после коммита: строка НЕ входит в выборку PENDING; эффект
       зафиксирован; строка журнала ссылается на `aggregate_id`
       обработанного события.
     - отчёт:
       - `statusBefore` (String) — статус строки до обработки
         ("PENDING");
       - `statusAfter` (String) — статус строки после обработки
         ("PROCESSED");
       - `processedAtSet` (Boolean) — `processed_at` заполнен
         (true);
       - `sideEffectCount` (Long) — строк журнала для aggregate_id
         (1);
       - `pendingCountAfter` (Long) — количество PENDING-строк с
         этим id (0);
       - `journalMatchesEvent` (Boolean) — `product_id` строки
         журнала = `aggregate_id` события (true).
- Стартовый код (добавить в `OutboxService`):

```java
    /**
     * Задание 06: пометка события как обработанного (эффект +
     * пометка атомарно).
     * Отчёт: statusBefore / statusAfter (String),
     * processedAtSet / journalMatchesEvent (Boolean),
     * sideEffectCount / pendingCountAfter (Long).
     */
    public Map<String, Object> markProcessedReport(Long outboxId) {
        // TODO: statusBefore — до tx; ОДНА tx: OperationLog
        //       (aggregateId, "OUTBOX_ORDER_CREATED", 1) +
        //       status=PROCESSED + processedAt + save; после
        //       коммита — свежие чтения; отчёт.
        throw new UnsupportedOperationException("TASK-06");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK06Test#markProcessedMovesRowOutOfPending
```

- Критерий приёмки:
  - тест зелёный;
  - фикстура — одна строка outbox (PENDING);
  - `markProcessedReport(<id строки>)` → `statusBefore = "PENDING"`,
    `statusAfter = "PROCESSED"`, `processedAtSet = true`,
    `sideEffectCount = 1`, `pendingCountAfter = 0`,
    `journalMatchesEvent = true`;
  - в БД (native-SELECT) строка PROCESSED с `processed_at` не null,
    PENDING-строк с этим id — 0, строка журнала с
    `product_id` = `aggregate_id` — 1.
- Смысл задания (контраст с заданием 05):
  - эффект «внешний» (задание 05) откатить нельзя — поэтому
    идемпотентность жила в обработчике; здесь эффект БД-локален
    (строка журнала в той же базе) — и эффект с пометкой
    записываются в ОДНОЙ транзакции: либо и эффект, и PROCESSED,
    либо ни того, ни другого;
  - строка не может «зависнуть» в PROCESSED без эффекта (эффект
    закоммичен, а пометка потеряна) — такого состояния по построению
    нет;
  - переход PENDING -> PROCESSED вынимает строку из очереди:
    poller больше её не увидит (задания 07–09).
- Подсказка (не решение):
  - `statusBefore` считайте ДО начала транзакции обработки;
  - `pendingCountAfter` — `count(*)` по `status = 'PENDING'` после
    коммита, а не «я её убрал из коллекции».
