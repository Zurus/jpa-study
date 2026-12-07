# Задание 04. Удаление исчезнувшего OrderItem

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 4/10
- Что нужно сделать:
  1. В сервисе добавьте метод
     `void removeOrderItem(Long orderId, Long itemId)` в
     транзакции: загрузите управляемый `Order`
     (`em.find(Order.class, orderId)`) и удалите элемент с
     `itemId` из его коллекции `items` (orphanRemoval выполняет
     физическое удаление). `orderItemRepository.deleteById()`
     НЕ используйте.
  2. Методы заданий 01–03 не изменяйте.
  Тест создаёт товар, заказ и два элемента (A: p1, qty=1,
  price=10.00; B: p2, qty=2, price=5.00), вызывает
  `removeOrderItem(orderId, id(A))` и проверяет: остался только B
  (с тем же id и ценностями); заказ продолжает существовать.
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

    /** Тема 37, задание 03. */
    public void updateOrderItem(Long orderId, OrderItemDto updated) {
        // уже реализовано в задании 03
        throw new UnsupportedOperationException("TASK-03");
    }

    /**
     * Тема 37, задание 04: удалить элемент заказа из managed-
     * коллекции (orphanRemoval выполняет DELETE); deleteById не
     * используется.
     */
    public void removeOrderItem(Long orderId, Long itemId) {
        // TODO: тема 37, задание 04
        throw new UnsupportedOperationException("TASK-04");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK04Test#removesItem
```

- Критерий приёмки:
  - тест зелёный;
  - удалён только элемент A (B остался с тем же id);
  - заказ продолжает существовать.
- Подсказка (не решение):
  удаление — это `managedCollection.remove(entity)`, а не вызов
  repository.
