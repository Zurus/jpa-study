# Задание 07. Запрет отрицательного quantity

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 7/10
- Что нужно сделать:
  1. Уточните метод `synchronizeOrderItems`: если хотя бы одно DTO в
     входной коллекции имеет `quantity < 0` — бросьте
     `IllegalArgumentException` **до commit** (проверка в памяти,
     до flush; транзакция откатывается и частичных изменений в БД
     нет).
  2. Иные методы не изменяйте.
  Тест создаёт товар, заказ и элемент A (p1, qty=1, price=10.00),
  вызывает синхронизацию с коллекцией [A обновлённый (qty=2), новый
  элемент с quantity = -1] и проверяет: брошен
  `IllegalArgumentException`; в БД изменений нет — только A с
  старым quantity = 1 (и «валидное» обновление A не применено),
  нового элемента нет.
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
     * Тема 37, задания 05–07: полная синхронизация Order.items,
     * пересчёт totalAmount; DTO с quantity < 0 —
     * IllegalArgumentException до commit (полный откат).
     * Контракт и счётчики — README темы 37.
     */
    public OrderItemsSyncResult synchronizeOrderItems(Long orderId, List<OrderItemDto> incomingItems) {
        // TODO: тема 37, задания 05–07
        throw new UnsupportedOperationException("TASK-05");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK07Test#negativeQuantityRejected
```

- Критерий приёмки:
  - тест зелёный;
  - брошен `IllegalArgumentException`;
  - откат: A не обновлён (quantity старый), нового элемента нет.
- Подсказка (не решение):
  проверка выполняется в цикле по входной коллекции, пока не
  изменён ни один сущностный объект.
