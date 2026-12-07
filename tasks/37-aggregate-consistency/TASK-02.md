# Задание 02. Добавление нового OrderItem

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 2/10
- Что нужно сделать:
  1. В сервисе из задания 01 добавьте метод
     `void addOrderItem(Long orderId, OrderItemDto item)` в
     транзакции: загрузите управляемый `Order`
     (`em.find(Order.class, orderId)`) и добавьте в его **уже
     загруженную** коллекцию `items` новый `OrderItem` (товар по
     `productId`, quantity, price) с обратной ссылкой на заказ.
  2. Метод `createOrder` из задания 01 не измените.
  Тест создаёт товар, заказ и первый элемент (A, qty=1, price=10.00),
  вызывает `addOrderItem` с DTO без id (второй товар, qty=3,
  price=5.00) и проверяет: элементов два; id первого элемента
  сохранён; у нового элемента верные productId, quantity и price.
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

    /**
     * Тема 37, задание 01: создать Order с элементами в одной
     * транзакции (новый Order + новые OrderItem с обратной
     * ссылкой). Возврат — id созданного заказа.
     */
    public Long createOrder(List<OrderItemDto> items) {
        // уже реализовано в задании 01
        throw new UnsupportedOperationException("TASK-01");
    }

    /**
     * Тема 37, задание 02: добавить новый элемент (DTO без id) в
     * существующий заказ; сохранение выполняет dirty-checking
     * управляемой коллекции.
     */
    public void addOrderItem(Long orderId, OrderItemDto item) {
        // TODO: тема 37, задание 02
        throw new UnsupportedOperationException("TASK-02");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK02Test#addsNewItem
```

- Критерий приёмки:
  - тест зелёный;
  - элементов заказа стало два; id первого элемента сохранён;
  - у нового элемента верные productId, quantity и price.
- Подсказка (не решение):
  коллекция уже загружена вместе с родителем — добавлять элемент в
  другую (созданную заново) коллекцию бессмысленно.
