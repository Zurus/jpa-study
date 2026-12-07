# Задание 06. Пересчёт totalAmount

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 6/10
- Что нужно сделать:
  1. Уточните метод `synchronizeOrderItems` из задания 05: после
     применения всех изменений (создание/обновление/удаление)
     **пересчитайте `totalAmount`** управляемого Order как сумму
     `quantity * price` по оставшимся элементам и запишите его
     полем заказа (`order.setTotalAmount(…)`); запись поля —
     dirty UPDATE строки orders.
  2. Иные методы не изменяйте.
  Тест создаёт два товара, заказ и элементы A (p1, qty=2,
  price=10.00) и B (p2, qty=1, price=5.00), вызывает синхронизацию
  с коллекцией [A обновлённый (qty=3)] и проверяет:
  updated=1, deleted=1, created=0, ignored=0; в БД ровно A;
  `total_amount` = 30.00 (3 × 10.00).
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
     * Тема 37, задания 05–06: полная синхронизация Order.items с
     * входной коллекцией DTO + пересчёт totalAmount по оставшимся
     * элементам. Контракт и счётчики — README темы 37.
     */
    public OrderItemsSyncResult synchronizeOrderItems(Long orderId, List<OrderItemDto> incomingItems) {
        // TODO: тема 37, задания 05–06
        throw new UnsupportedOperationException("TASK-05");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK06Test#recalculatesTotalAmount
```

- Критерий приёмки:
  - тест зелёный;
  - результат (0, 1, 1, 0);
  - в БД ровно A; `total_amount` = 30.00.
- Подсказка (не решение):
  сумма считается по КОЛЛЕКЦИИ после всех изменений (созданные и
  обновлённые элементы уже входят в неё, удалённые — нет).
