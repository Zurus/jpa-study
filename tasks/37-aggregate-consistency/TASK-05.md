# Задание 05. Полная синхронизация items

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 5/10
- Что нужно сделать:
  1. В сервисе добавьте метод
     `OrderItemsSyncResult synchronizeOrderItems(Long orderId,
     List<OrderItemDto> incomingItems)` в транзакции. Алгоритм:
     - загрузите управляемый `Order` (`em.find(Order.class, orderId)`);
     - DTO **без id** → новый `OrderItem` (товар по `productId`) с
       обратной ссылкой и добавлением в коллекцию; счётчик
       `created`;
     - DTO **с id собственного элемента** (`item.order.id ==
       orderId`) → обновить quantity и price существующей строки
       (id сохраняется); счётчик `updated`;
     - элемент заказа, **отсутствующий** во входной коллекции →
       удалить из managed-коллекции (orphanRemoval); счётчик
       `deleted`;
     - DTO **с чужим** (другого заказа) или **несуществующим** id →
       не применять; счётчик `ignored`.
     Пустая входная коллекция допустима: удаляются все элементы
     данного заказа. Элементы других заказов не трогаются.
     Возврат — `OrderItemsSyncResult(created, updated, deleted,
     ignored)` (record из стартового кода).
  2. Методы заданий 01–04 не изменяйте.
  Тест создаёт товар, заказ и элементы A (p1, qty=1, price=10.00)
  и C (p1, qty=2, price=20.00), вызывает синхронизацию с
  коллекцией [A обновлённый (qty=4), новый (p2, qty=1, price=5.00)]
  и проверяет: created=1, updated=1, deleted=1, ignored=0; в БД
  ровно A (с тем же id) и новый элемент; C отсутствует.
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
     * Тема 37, задание 05: полная синхронизация Order.items с
     * входной коллекцией DTO (создать/обновить/удалить, чужие id —
     * игнор). Полный контракт и определение счётчиков — README
     * темы 37.
     */
    public OrderItemsSyncResult synchronizeOrderItems(Long orderId, List<OrderItemDto> incomingItems) {
        // TODO: тема 37, задание 05
        throw new UnsupportedOperationException("TASK-05");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK05Test#fullSync
```

- Критерий приёмки:
  - тест зелёный;
  - результат (1, 1, 1, 0);
  - в БД ровно A (с тем же id) и новый элемент; C удалён.
- Подсказка (не решение):
  проход «удаления» делайте по копиям списка (например
  `new ArrayList<>(items)`), иначе — ConcurrentModificationException.
