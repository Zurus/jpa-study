# Задание 03. Отсутствие outbox-записи при rollback

- Тема: Transactional outbox
- Difficulty: 3/10
- Что нужно сделать:
  1. В сервисе `OutboxService` добавьте метод
     `Map<String, Object> rollbackNoOutboxReport(String clientOrderId, Long productId, int quantity, String price)`
     — демонстрация, что при откате бизнес-операции outbox-записи
     НЕ ОСТАЁТСЯ:
     - одна транзакция: `Order` (как в задании 01) + `OutboxEvent`
       (как в задании 01);
     - детерминированная симуляция сбоя: ПОСЛЕ обоих сохранений, но
       ДО коммита, выполняется «падающий шаг» (например, уведомление
       downstream) — бросает исключение; исключение перехватывается
       внутри метода (наружу метод исключение не выбрасывает);
     - транзакция откатывается; метод перечитывает оба факта и
       собирает отчёт.
     - отчёт:
       - `rollbackHappened` (Boolean) — падающий шаг сработал и
         транзакция откатилась (true);
       - `orderExists` (Boolean) — заказ в БД отсутствует (false);
       - `outboxRowCount` (Long) — строк outbox c event_id =
         clientOrderId (0).
- Стартовый код (добавить в `OutboxService`):

```java
    /**
     * Задание 03: при rollback outbox-записи нет.
     * Отчёт: rollbackHappened (Boolean), orderExists (Boolean),
     * outboxRowCount (Long).
     */
    public Map<String, Object> rollbackNoOutboxReport(String clientOrderId,
                                                      Long productId,
                                                      int quantity,
                                                      String price) {
        // TODO: одна tx: Order + OutboxEvent + падающий шаг ДО
        //       коммита (RuntimeException, перехватить снаружи
        //       tx.execute); перечитать; отчёт.
        throw new UnsupportedOperationException("TASK-03");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK03Test#rollbackLeavesNoOutboxRow
```

- Критерий приёмки:
  - тест зелёный;
  - `rollbackNoOutboxReport("T42-03-order", <id товара>, 1, "10.00")`
    → `rollbackHappened = true`, `orderExists = false`,
    `outboxRowCount = 0`;
  - в БД (native-SELECT) нет ни заказа с `client_order_id =
    'T42-03-order'`, ни строки outbox с `event_id = 'T42-03-order'`.
- Смысл задания (и контраст с заданием 10):
  - из-за того, что событие записано в ОДНОЙ транзакции с
    бизнес-данными, откат уносит ОБА факта: «событие о несуществующем
    заказе» физически не может остаться в outbox-журнале;
  - это и есть защита, которой не имеет вариант «событие отдельно,
    бизнес отдельно» (задание 10): там событие закоммичено в своей
    транзакции и переживает откат бизнес-операции.
- Подсказка (не решение):
  - падающий шаг — детерминированный: `throw new
    RuntimeException("downstream failure")` внутри лямбды
    `tx.execute` — транзакция откатится сама;
  - `rollbackHappened` — факт перехвата исключения на границе
    `tx.execute`, а не «попробовал и не получил» — различайте
    «откат случился» от «операция просто не выполнялась».
