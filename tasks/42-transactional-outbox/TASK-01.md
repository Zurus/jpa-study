# Задание 01. Создание Order и события в одной транзакции

- Тема: Transactional outbox
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java` сервис
     `com.example.jpalab.service.OutboxService` (бин
     `outboxService`; конструктор: `OrderRepository`,
     `OutboxEventRepository`, `OperationLogRepository`,
     `PlatformTransactionManager`) и добавьте метод
     `Map<String, Object> createOrderWithOutboxReport(String clientOrderId, Long productId, int quantity, String price)`
     — создание заказа И события об этом в ОДНОЙ транзакции:
     - в одной транзакции: сохранить `Order` (статус NEW,
       `clientOrderId`, один `OrderItem` (продукт, количество, цена),
       `totalAmount` = price × quantity) и сохранить `OutboxEvent`
       (`eventId` = clientOrderId, `type` = `"ORDER_CREATED"`,
       `aggregateId` = id сохранённого заказа, `payload` — строка
       вида `{"orderId":<id>,"total":"<total>"}`, `status` =
       `"PENDING"`, `createdAt` = сейчас);
     - после коммита перечитать оба факта (новая транзакция/чтение)
       и собрать отчёт.
     - отчёт:
       - `orderExists` (Boolean) — заказ закоммичен (true);
       - `outboxRowCount` (Long) — количество строк outbox c
         event_id = clientOrderId (1);
       - `bothCommitted` (Boolean) — после коммита видны И заказ, И
         событие (true);
       - `statusPending` (Boolean) — событие в статусе PENDING
         (true).
- Стартовый код (создать `src/main/java/com/example/jpalab/service/OutboxService.java`):

```java
package com.example.jpalab.service;

import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.OperationLogRepository;
import com.example.jpalab.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

@Service("outboxService")
public class OutboxService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final OperationLogRepository operationLogRepository;
    private final TransactionTemplate tx;

    public OutboxService(OrderRepository orderRepository,
                         OutboxEventRepository outboxEventRepository,
                         OperationLogRepository operationLogRepository,
                         PlatformTransactionManager transactionManager) {
        this.orderRepository = orderRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.operationLogRepository = operationLogRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Задание 01: Order + OutboxEvent в одной транзакции.
     * Отчёт: orderExists (Boolean), outboxRowCount (Long),
     * bothCommitted (Boolean), statusPending (Boolean).
     */
    public Map<String, Object> createOrderWithOutboxReport(String clientOrderId,
                                                           Long productId,
                                                           int quantity,
                                                           String price) {
        // TODO: одна транзакция (TransactionTemplate): save Order
        //       (NEW, clientOrderId, один OrderItem, totalAmount) +
        //       save OutboxEvent(eventId=clientOrderId,
        //       type="ORDER_CREATED", aggregateId=order.id,
        //       payload={"orderId":...,"total":"..."},
        //       status="PENDING", createdAt=now); после коммита —
        //       перечитать и собрать отчёт.
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t42.TASK01Test#orderAndEventCommitTogether
```

- Критерий приёмки:
  - тест зелёный;
  - `createOrderWithOutboxReport("T42-01-order", <id товара>, 3, "10.00")`
    → `orderExists = true`, `outboxRowCount = 1`, `bothCommitted = true`,
    `statusPending = true`;
  - в БД (native-SELECT) ровно один заказ с `client_order_id =
    'T42-01-order'` и ровно одна строка outbox с `event_id =
    'T42-01-order'`, `status = 'PENDING'`, `aggregate_id` = id заказа.
- Почему «в одной транзакции» (смысл темы):
  - событие о заказе и сам заказ — два факта об одном событии мира;
    если они попадут в разные транзакции, любой сбой между ними
    даст либо «событие без данных» (задание 10), либо «данные без
    события» (событие потеряно — доставка никогда не случится);
  - одна транзакция делает пару неразделимой: либо оба закоммичены,
    либо обоих нет (задание 03).
- Подсказка (не решение):
  - `aggregateId` узнаётся только ПОСЛЕ `save(order)` (IDENTITY:
    id появляется после вставки) — сначала заказ, потом событие;
  - `payload` — обычная строка (никакой JSON-библиотеки не нужно),
    порядок полей не важен;
  - «bothCommitted» проверяйте перечитыванием после выхода из
    транзакции, а не внутри неё (внутри транзакции видно и
    незакоммиченное).
