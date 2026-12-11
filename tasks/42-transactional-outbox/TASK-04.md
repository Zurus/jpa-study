# Задание 04. Повторная обработка outbox-записи

- Тема: Transactional outbox
- Difficulty: 4/10
- Что нужно сделать:
  1. В сервисе `OutboxService` добавьте метод
     `Map<String, Object> reprocessOutboxReport(Long outboxId)`
     — повторная обработка одной outbox-записи без дублей эффекта:
     - ВЫЗОВ 1 (строка PENDING): в одной транзакции — «доставка»
       (вставить строку в журнал `OperationLog`:
       `productId` = `aggregate_id` события, `kind` =
       `"OUTBOX_ORDER_CREATED"`, `amount` = 1) и пометка события
       обработанным (`status` = `"PROCESSED"`,
       `processedAt` = сейчас);
     - ВЫЗОВ 2 (повторная обработка той же записи): строка уже
       PROCESSED — обработчик ПРОПУСКАЕТ её: ни вставки в журнал,
       ни повторной пометки (доставка «at-least-once»: обработчик
       обязан выдержать повторный вызов, не дублируя эффект);
     - метод сам выполняет оба вызова подряд и собирает отчёт.
     - отчёт:
       - `processingInvocations` (Long) — сколько раз выполнялась
         процедура обработки (2);
       - `skippedInvocations` (Long) — сколько вызовов пропустило
         запись как уже обработанную (1);
       - `sideEffectCount` (Long) — количество строк журнала для
         aggregate_id события с kind = OUTBOX_ORDER_CREATED (1);
       - `duplicates` (Long) — дубли эффектов: sideEffectCount
         минус 1 (0);
       - `rowStatus` (String) — итоговый статус строки
         ("PROCESSED").
- Стартовый код (добавить в `OutboxService`):

```java
    /**
     * Задание 04: повторная обработка outbox-записи.
     * Отчёт: processingInvocations / skippedInvocations /
     * sideEffectCount / duplicates (Long), rowStatus (String).
     */
    public Map<String, Object> reprocessOutboxReport(Long outboxId) {
        // TODO: процедурный помощник processOnce(outboxId):
        //       загрузить строку; если PROCESSED -> вернуть
        //       'skipped'; иначе в одной tx: OperationLog
        //       (aggregateId, "OUTBOX_ORDER_CREATED", 1) +
        //       status=PROCESSED + processedAt; метод вызывает
        //       processOnce ДВАЖДЫ и собирает отчёт.
        throw new UnsupportedOperationException("TASK-04");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK04Test#reprocessAlreadyProcessedRowIsSkipped
```

- Критерий приёмки:
  - тест зелёный;
  - фикстура — одна строка outbox (PENDING);
  - `reprocessOutboxReport(<id строки>)` → `processingInvocations =
    2`, `skippedInvocations = 1`, `sideEffectCount = 1`,
    `duplicates = 0`, `rowStatus = "PROCESSED"`;
  - в БД (native-SELECT) строка PROCESSED с `processed_at` не null,
    строк журнала `OUTBOX_ORDER_CREATED` для aggregate_id ровно 1.
- Смысл задания:
  - «доставка» из outbox — at-least-once: та же строка может попасть
    в обработчик повторно (перезапуск poller'а, дубль опроса, сбой
    после эффекта);
  - защита от дубля эффекта здесь — СОСТОЯНИЕ строки: PROCESSED
    означает «доставлено», повторный вызов — чистый no-op;
  - дубль заметен именно по СЧЁТУ строк `OperationLog` (у журнала
    нет UNIQUE-ограничений — тема 39).
- Границы темы:
  - тема 39 (optimistic retry): здесь нет версионного конфликта и
    retry-цикла — «повтор» это повторный вызов процедуры обработки,
    решаемый состоянием строки, а не повтором конфликтующего UPDATE.
- Подсказка (не решение):
  - проверяйте статус ДО любой записи (загрузка строки в начале
    `processOnce`);
  - счётчик дублей считайте как `sideEffectCount - 1`, а не по
    логике вызовов — так отчёт честно отражает состояние БД.
