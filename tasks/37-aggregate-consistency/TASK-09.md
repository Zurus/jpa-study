# Задание 09. Атомарность: ошибка при создании

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 9/10
- Что нужно сделать:
  1. Уточните метод `createOrder`: **все** `productId` входных DTO
     должны существовать в БД — иначе бросьте
     `IllegalArgumentException` **до commit** (явная проверка
     существования товаров в начале транзакции; транзакция
     откатывается полностью — не остаётся ни строки orders, ни
     строк order_items, даже валидные элементы не сохраняются
     «частично»).
  2. Иные методы не изменяйте.
  Тест создаёт один товар, вызывает `createOrder` с коллекцией
  [элемент с существующим товаром, элемент с несуществующим
  productId = 999_999] и проверяет: брошен
  `IllegalArgumentException`; дельта числа строк orders и
  order_items равна нулю (атомарность: заказ не создан ни
  целиком, ни частично).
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

    /**
     * Тема 37, задания 01, 09: создать Order с элементами в одной
     * транзакции; все productId должны существовать в БД, иначе
     * IllegalArgumentException до commit (полный откат: ни Order,
     * ни элементов).
     */
    public Long createOrder(List<OrderItemDto> items) {
        // TODO: уточнение задания 09 — валидация productId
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
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK09Test#invalidProductRollsBackWholeOrder
```

- Критерий приёмки:
  - тест зелёный;
  - брошен `IllegalArgumentException`;
  - атомарность: ни строка orders, ни строки order_items не
    появились.
- Подсказка (не решение):
  без явной проверки несуществующий товар даст `DataIntegrityViolationException`
  на flush (нарушение FK) — откат всё равно полный, но контракт
  требует понятную `IllegalArgumentException`.
