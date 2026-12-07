# Задание 03. Обновление существующего OrderItem

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 3/10
- Что нужно сделать:
  1. В сервисе добавьте метод
     `void updateOrderItem(Long orderId, OrderItemDto updated)` в
     транзакции: загрузите управляемый `Order`
     (`em.find(Order.class, orderId)`) и найдите в его коллекции
     `items` элемент с id из DTO; обновите его **quantity и price**
     (id строки сохраняется). `productId` DTO не применяется —
     элемент остаётся на своём товаре (контракт темы, README).
  2. Методы заданий 01–02 не изменяйте.
  Тест создаёт товар, заказ и элемент A (p1, qty=1, price=10.00),
  вызывает `updateOrderItem` с DTO {id: id(A), qty: 5, price: 7.50}
  и проверяет: id элемента не изменился; quantity и price
  обновлены.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.dto.OrderItemDto;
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

    /**
     * Тема 37, задание 03: обновить quantity и price элемента
     * заказа (DTO со своим id); id строки сохраняется.
     */
    public void updateOrderItem(Long orderId, OrderItemDto updated) {
        // TODO: тема 37, задание 03
        throw new UnsupportedOperationException("TASK-03");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK03Test#updatesExistingItem
```

- Критерий приёмки:
  - тест зелёный;
  - id элемента не изменился (пересоздание строки запрещено);
  - quantity и price обновлены.
- Подсказка (не решение):
  ищите элемент в уже загруженной коллекции управляемого заказа и
  меняйте поля существующего сущностного объекта — Hibernate сам
  выполнит UPDATE.
