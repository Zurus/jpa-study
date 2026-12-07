# Задание 08. CANCELLED-заказ: изменение запрещено

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 8/10
- Что нужно сделать:
  1. В сервисе добавьте метод `void cancelOrder(Long orderId)` в
     транзакции: загрузите управляемый `Order`
     (`em.find(Order.class, orderId)`) и установите
     `status = CANCELLED` (одиночный UPDATE строки orders).
  2. Уточните метод `synchronizeOrderItems`: если
     `order.getStatus() == CANCELLED` — бросьте
     `IllegalStateException` до любых изменений (CANCELLED —
     конечное состояние заказа).
  3. Иные методы не изменяйте.
  Тест создаёт два товара, заказ и элемент A (p1, qty=1,
  price=10.00); вызывает `cancelOrder` (проверяет, что статус в
  БД стал CANCELLED), затем `synchronizeOrderItems` с коллекцией
  [A обновлённый (qty=2), новый (p2, qty=1, price=5.00)] и
  проверяет: брошен `IllegalStateException`; изменений нет —
  только A с quantity = 1; статус остаётся CANCELLED.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.dto.OrderItemsSyncResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderAggregateService {

    // TODO: инъекции — EntityManager (@PersistenceContext),
    //       ProductRepository, OrderRepository и TransactionTemplate
    //       на PlatformTransactionManager (паттерн — сервисы тем 30/31/36).

    /** Тема 37, задание 01. */
    public Long createOrder(List<OrderItemDto> items) {
        // уже реализовано в задании 01
        throw new UnsupportedOperationException("TASK-01");
    }

    /** Тема 37, задание 02. */
    public void addOrderItem(Long orderId, OrderItemDto item) {
        // уже реализовано в задании 02
        throw new UnsupportedOperationException("TASK-02");
    }

    /** Тема 37, задание 03. */
    public void updateOrderItem(Long orderId, OrderItemDto updated) {
        // уже реализовано в задании 03
        throw new UnsupportedOperationException("TASK-03");
    }

    /** Тема 37, задание 04. */
    public void removeOrderItem(Long orderId, Long itemId) {
        // уже реализовано в задании 04
        throw new UnsupportedOperationException("TASK-04");
    }

    /**
     * Тема 37, задания 05–08: полная синхронизация Order.items,
     * пересчёт totalAmount, запрет quantity < 0; CANCELLED-заказ —
     * IllegalStateException до изменений. Контракт и счётчики —
     * README темы 37.
     */
    public OrderItemsSyncResult synchronizeOrderItems(Long orderId, List<OrderItemDto> incomingItems) {
        // TODO: тема 37, задания 05–08
        throw new UnsupportedOperationException("TASK-05");
    }

    /**
     * Тема 37, задание 08: перевести заказ в CANCELLED
     * (одиночный UPDATE строки orders).
     */
    public void cancelOrder(Long orderId) {
        // TODO: тема 37, задание 08
        throw new UnsupportedOperationException("TASK-08");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK08Test#cancelledOrderRejectsChanges
```

- Критерий приёмки:
  - тест зелёный;
  - после `cancelOrder` статус в БД = CANCELLED;
  - синхронизация CANCELLED-заказа бросает `IllegalStateException`;
  - элементы не тронуты, статус не изменился.
- Подсказка (не решение):
  проверка статуса — первое действие метода после загрузки заказа.
