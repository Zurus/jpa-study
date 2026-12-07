# Задание 01. Создание Order с элементами

- Тема: Aggregate consistency: Order и OrderItems
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java/com/example/jpalab/service/` сервис
     `OrderAggregateService` по стартовому коду ниже (бин
     `orderAggregateService`).
  2. Реализуйте метод
     `Long createOrder(List<OrderItemDto> items)` в транзакции:
     создайте новый `Order` (статус NEW — значение
     `@Builder.Default`) и для каждого входного DTO (без id) — новый
     `OrderItem` (товар по `productId`, quantity, price) **с
     обратной ссылкой** `item.setOrder(order)` и добавлением в
     коллекцию управляемого заказа; сохранение элементов делает
     cascade маппинга `Order.items`. Возвратите id созданного
     заказа.
  Тест создаёт два товара, вызывает `createOrder` с двумя DTO без
  id и проверяет: id заказа возвращён; строка заказов создана со
  статусом NEW; в `order_items` ровно два элемента с верными
  productId/quantity/price.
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
     * ссылкой). Возврат — id созданного заказа. Полный контракт —
     * README темы 37.
     */
    public Long createOrder(List<OrderItemDto> items) {
        // TODO: тема 37, задание 01
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t37.TASK01Test#createsOrderWithItems
```

- Критерий приёмки:
  - тест зелёный;
  - возвращён id существующей строки orders;
  - статус заказа NEW; в `order_items` два элемента с верными
    productId, quantity и price.
- Подсказка (не решение):
  элементы сохраняет cascade маппинга — ваша работа: обратная
  ссылка и добавление в коллекцию УПРАВЛЯЕМОГО заказа в транзакции.
