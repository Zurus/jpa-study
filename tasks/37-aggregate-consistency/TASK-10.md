# Задание 10. Detached Order без merge

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 10/10
- Что нужно сделать:
  1. В сервисе добавьте метод
     `Object[] detachedOrderModification(Long orderId,
     List<OrderItemDto> intendedItems)`:
     - **tx1** — загрузите Order (инициализировав коллекцию
       `items`) и закройте транзакцию (заказ detached);
     - **вне сессии** — замените содержимое его коллекции в
       памяти: `clear()` + новые transient-элементы из
       `intendedItems` (DTO без id, товар по `productId`) с
       обратной ссылкой на detached-заказ; merge НЕ выполняйте;
     - **tx2** — нейтивно (native-SELECT) посчитайте число
       элементов этого заказа в БД;
     - верните `Object[]{inMemorySize, dbCount}` — размер
       коллекции в памяти и число строк order_items в БД.
  2. Иные методы не изменяйте.
  Тест создаёт два товара, заказ и элемент A (p1, qty=1,
  price=10.00), вызывает метод с коллекцией [новый (p2, qty=1,
  price=5.00)] и проверяет: `inMemorySize` = 1 (в памяти
  коллекция «приняла» новый элемент), `dbCount` = 1 (в БД по-
  прежнему только A); DML не выполняется (0 INSERT/UPDATE/DELETE
  по order_items и orders — `SqlCapture`).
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

    /** Тема 37, задания 01, 09. */
    public Long createOrder(List<OrderItemDto> items) {
        // уже реализовано в задании 09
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

    /** Тема 37, задания 05–08. */
    public OrderItemsSyncResult synchronizeOrderItems(Long orderId, List<OrderItemDto> incomingItems) {
        // уже реализовано в задании 08
        throw new UnsupportedOperationException("TASK-05");
    }

    /** Тема 37, задание 08. */
    public void cancelOrder(Long orderId) {
        // уже реализовано в задании 08
        throw new UnsupportedOperationException("TASK-08");
    }

    /**
     * Тема 37, задание 10: демонстрация ловушки — изменение
     * DETACHED-заказа вне сессии без merge; отчёт
     * Object[]{inMemorySize, dbCount}.
     */
    public Object[] detachedOrderModification(Long orderId, List<OrderItemDto> intendedItems) {
        // TODO: тема 37, задание 10
        throw new UnsupportedOperationException("TASK-10");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK10Test#detachedOrderNotSavedWithoutMerge
```

- Критерий приёмки:
  - тест зелёный;
  - `inMemorySize` = 1, `dbCount` = 1;
  - в БД по-прежнему только A (id, productId, quantity, price);
  - DML не выполнено (0 INSERT/UPDATE/DELETE по order_items и
    orders).
- Подсказка (не решение):
  Hibernate следит только за УПРАВЛЯЕМЫМИ инстансами: после
  закрытия tx1 объект — обычная Java-сущность, и любые изменения
  его полей/коллекций до merge не видны сессии.
