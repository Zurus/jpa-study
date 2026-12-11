# Задание 02. Outbox-запись после успешного создания Order

- Тема: Transactional outbox
- Difficulty: 2/10
- Что нужно сделать:
  1. В сервисе `OutboxService` добавьте метод
     `Map<String, Object> outboxRecordReport(String clientOrderId, Long productId, int quantity, String price)`
     — создание заказа с событием (как в задании 01) с проверкой, что
     закоммиченная outbox-ЗАПИСЬ корректно описывает бизнес-факт и
     готова к доставке:
     - одна транзакция: `Order` (как в задании 01) + `OutboxEvent`;
     - после коммита загрузить строку outbox (по event_id =
       clientOrderId) и проверить её содержимое:
       - тип события = `"ORDER_CREATED"`;
       - `aggregateId` совпадает с id созданного заказа;
       - `payload` содержит id созданного заказа (строка вида
         `{"orderId":<id>,"total":"<total>"}`);
       - `createdAt` заполнен;
       - статус PENDING (запись «лежит» в очереди на доставку).
     - отчёт:
       - `recordId` (Long) — id строки outbox;
       - `committedRowVisible` (Boolean) — строка видна после
         коммита (true);
       - `typeMatches` (Boolean) — type = ORDER_CREATED (true);
       - `aggregateIdMatches` (Boolean) — aggregateId = id заказа
         (true);
       - `payloadHasOrderId` (Boolean) — payload содержит id заказа
         (true);
       - `createdAtSet` (Boolean) — createdAt не null (true);
       - `statusIsPending` (Boolean) — статус PENDING (true).
- Стартовый код (добавить в `OutboxService`):

```java
    /**
     * Задание 02: outbox-запись после успешного создания Order.
     * Отчёт: recordId (Long), committedRowVisible / typeMatches /
     * aggregateIdMatches / payloadHasOrderId / createdAtSet /
     * statusIsPending (Boolean).
     */
    public Map<String, Object> outboxRecordReport(String clientOrderId,
                                                  Long productId,
                                                  int quantity,
                                                  String price) {
        // TODO: как задание 01 (одна tx: Order + OutboxEvent);
        //       после коммита загрузить строку по event_id и
        //       проверить поля; отчёт.
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK02Test#outboxRecordHasCorrectReferences
```

- Критерий приёмки:
  - тест зелёный;
  - `outboxRecordReport("T42-02-order", <id товара>, 2, "5.50")` →
    `recordId != null`, `committedRowVisible = true`,
    `typeMatches = true`, `aggregateIdMatches = true`,
    `payloadHasOrderId = true`, `createdAtSet = true`,
    `statusIsPending = true`;
  - в БД (native-SELECT) строка outbox: `type = 'ORDER_CREATED'`,
    `aggregate_id` = id заказа, `created_at` не null, `status =
    'PENDING'`.
- Чем задание отличается от 01:
  - задание 01 проверяет АТОМАРНОСТЬ пары «заказ + событие» (оба
    закоммичены); задание 02 — ДАННЫЙ КОНТРАКТ записи: обработчик
    (задания 04–09) работает по `aggregate_id` и `payload`, поэтому
    запись должна корректно ссылаться на бизнес-факт;
  - здесь вы впервые читаете outbox-строку ПОСЛЕ коммита как будущий
    consumer.
- Подсказка (не решение):
  - переиспользуйте ту же «создать Order + событие» часть, что в
    задании 01 (вынесите в приватный помощник, если хотите);
  - `payloadHasOrderId` — достаточно, что строка payload содержит
    десятичную запись id заказа.
