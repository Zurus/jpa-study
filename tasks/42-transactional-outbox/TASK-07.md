# Задание 07. Обработка нескольких событий

- Тема: Transactional outbox
- Difficulty: 7/10
- Что нужно сделать:
  1. В сервисе `OutboxService` добавьте метод
     `Map<String, Object> processMultipleReport(String keyPrefix, Long productId, int count)`
     — полный цикл для ПАРТИИ: producer создаёт несколько заказов с
     событиями, consumer обрабатывает все:
     - producer: `count` заказов, каждый — в СВОЕЙ транзакции
       (как в задании 01): `clientOrderId` = keyPrefix + i
       (i = 1..count), один элемент (товар `productId`, цена
       `"10.00"`, количество 1), событие `ORDER_CREATED` (eventId =
       тот же keyPrefix + i, aggregateId = id заказа, status PENDING,
       createdAt);
     - consumer: пока есть PENDING-строки — забирать их и
       обрабатывать по стандартному шагу (задание 06: эффект +
       пометка в одной транзакции на событие); порядок в этом
       задании не проверяется (проверяется в задании 09).
     - отчёт (свежие чтения после обработки):
       - `eventsCreated` (Long) — создано событий (count);
       - `processed` (Long) — строк в статусе PROCESSED (count);
       - `pendingLeft` (Long) — оставшихся PENDING (0);
       - `sideEffectCount` (Long) — строк журнала
         OUTBOX_ORDER_CREATED, созданных этим прогоном (count);
       - `duplicates` (Long) — дубли эффектов: строк журнала
         больше, чем обработанных строк (0).
- Стартовый код (добавить в `OutboxService`):

```java
    /**
     * Задание 07: обработка нескольких событий.
     * Отчёт: eventsCreated / processed / pendingLeft /
     * sideEffectCount / duplicates (Long).
     */
    public Map<String, Object> processMultipleReport(String keyPrefix, Long productId, int count) {
        // TODO: producer: count x (своя tx: Order + OutboxEvent);
        //       consumer: цикл, пока есть PENDING — стандартный
        //       шаг задания 06 на строку; свежие чтения; отчёт.
        throw new UnsupportedOperationException("TASK-07");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK07Test#batchProcessingCoversAllEvents
```

- Критерий приёмки:
  - тест зелёный;
  - `processMultipleReport("T42-07", <id товара>, 5)` → `eventsCreated = 5`,
    `processed = 5`, `pendingLeft = 0`, `sideEffectCount = 5`,
    `duplicates = 0`;
  - в БД (native-SELECT) 5 заказов (client_order_id
    `T42-07-1`…`T42-07-5`), 5 строк outbox — все PROCESSED, 5 строк
    журнала `OUTBOX_ORDER_CREATED` (по одной на событие).
- Смысл задания:
  - outbox живёт партиями: poller за один прогон выбирает НЕСКОЛЬКО
    PENDING-строк;
  - инвариант партии: каждое событие доставлено ровно один раз —
    ни «пропущенная» строка (pendingLeft > 0), ни «двойная»
    доставка (duplicates > 0);
  - «пока есть PENDING» — цикл до освобождения очереди, а не
    «обработать первую выборку и забыть про хвост».
- Подсказка (не решение):
  - producer и consumer — разные участки вашего метода, но ОДИН
    поток: реальная конкурентность здесь не нужна, детерминированная
    партия важнее;
  - `duplicates` = `sideEffectCount - processed` (по строкам
    журнала, созданным этим прогоном).
