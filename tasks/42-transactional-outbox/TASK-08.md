# Задание 08. Ошибка обработки одного события

- Тема: Transactional outbox
- Difficulty: 8/10
- Что нужно сделать:
  1. В сервисе `OutboxService` добавьте метод
     `Map<String, Object> failingEventHandlerReport(String keyPrefix, Long productId, int count, int failAt)`
     — сбой одного события не роняет партию:
     - producer: `count` заказов с событиями, каждый — в СВОЕЙ
       транзакции (как в задании 07; clientOrderId/eventId =
       keyPrefix + i, i = 1..count);
     - consumer: обрабатывает PENDING-строки ПО ОДНОЙ, каждая — в
       СВОЕЙ транзакции (эффект + пометка, как в задании 06);
     - детерминированный сбой: обработчик события, стоящего на
       позиции `failAt` (0-based, считая по возрастанию id строк,
       выбранных этим прогоном), бросает исключение ДО пометки —
       транзакция этого события откатывается: ни эффекта, ни
       пометки; исключение перехватывается обработчиком (он
       продолжает работу с остальными строками, наружу метод
       исключение не выбрасывает);
     - отчёт (свежие чтения):
       - `totalCreated` (Long) — создано событий (count);
       - `processedCount` (Long) — строк в статусе PROCESSED
         (count − 1);
       - `failedCount` (Long) — событий, упавших при обработке (1);
       - `failedStillPending` (Boolean) — упавшая строка ОСТАЛАСЬ в
         PENDING (true — её подберёт следующий прогон: «dead letter»
         нет, строка не потеряна);
       - `failedHasSideEffect` (Boolean) — у упавшей строки НЕТ
         строки в журнале (false — откат унёс и эффект);
       - `othersProcessed` (Boolean) — все остальные строки
         PROCESSED (true);
       - `processorSurvived` (Boolean) — обработчик дожил до конца
         прогона (true).
- Стартовый код (добавить в `OutboxService`):

```java
    /**
     * Задание 08: ошибка обработки одного события.
     * Отчёт: totalCreated / processedCount / failedCount (Long),
     * failedStillPending / failedHasSideEffect / othersProcessed /
     * processorSurvived (Boolean).
     */
    public Map<String, Object> failingEventHandlerReport(String keyPrefix,
                                                         Long productId,
                                                         int count,
                                                         int failAt) {
        // TODO: producer как в задании 07; consumer: по одной
        //       строке (своя tx); на позиции failAt — throw ДО
        //       пометки (tx откатится), catch и продолжать;
        //       свежие чтения; отчёт.
        throw new UnsupportedOperationException("TASK-08");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK08Test#oneFailingEventDoesNotSinkBatch
```

- Критерий приёмки:
  - тест зелёный;
  - `failingEventHandlerReport("T42-08", <id товара>, 4, 1)` →
    `totalCreated = 4`, `processedCount = 3`, `failedCount = 1`,
    `failedStillPending = true`, `failedHasSideEffect = false`,
    `othersProcessed = true`, `processorSurvived = true`;
  - в БД (native-SELECT): ровно одна строка outbox `T42-08-*` в
    PENDING (это строка с id, стоящим на позиции `failAt + 1` в
    отсортированном по возрастанию наборе id), у неё нет строки
    журнала; остальные 3 — PROCESSED, по одной строке журнала.
- Смысл задания:
  - в партии «на событие — своя транзакция» поэтому сбой одного
    события откатывает ТОЛЬКО его: чужие эффекты и пометки не
    пострадали (в отличие от «весь прогон в одной tx» — там упал бы
    весь батч, и повторный прогон повторил бы уже доставленные);
  - упавшее событие не «теряется» и не «умирает»: строка остаётся
    PENDING и будет выбрана следующим прогоном (at-least-once на
    уровне журнала);
  - «без эффекта» — следствие одной транзакции на событие: эффект
    и пометка откатываются вместе (задание 06).
- Границы темы:
  - тема 39 (optimistic retry): здесь нет версионного конфликта и
    retry-цикла в обработчике — упавшее событие просто остаётся в
    очереди; повторный прогон в этом задании НЕ выполняется (объект
    изучения — изоляция сбоя, а не повтор).
- Подсказка (не решение):
  - «позиция failAt» — индексы строки в упорядоченном по возрастанию
    id списке PENDING-строк, которые consumer видит на этом прогоне;
  - отчёт строят ПОСЛЕ всего прогона, по свежим чтениям из БД, а не
    по переменным цикла.
