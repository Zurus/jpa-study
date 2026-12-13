# Кейс 37. Aggregate consistency без атомарности

- Тема: Aggregate consistency: Order и OrderItems (тема 37)
- Difficulty: 7/10
- Сценарий: создание заказа с элементами — строка orders, элементы
  order_items и totalAmount должны быть одной транзакционной
  единицей. Входной список содержит валидный элемент и элемент с
  несуществующим productId: сервис обязан упасть с
  `IllegalArgumentException`, и в БД не должно остаться НИ строки
  orders, НИ строк order_items (даже валидный элемент не сохраняется
  «частично»). Сейчас каждая запись фиксируется своей (авто-)
  транзакцией: ошибка на втором элементе оставляет в БД заказ и
  первый элемент без totalAmount.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioOrderTotalService.java`)
  и исправь его, чтобы несостоявшееся создание заказа не оставляло
  частичных строк в БД. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioOrderTotalService.java`):

```java
public Long createOrder(List<OrderItemDto> items) {
    Order order = new Order();
    order.setOrderDate(LocalDateTime.now());
    order = orderRepository.save(order);

    BigDecimal total = BigDecimal.ZERO;
    for (OrderItemDto dto : items) {
        Product product = productRepository.findById(dto.productId())
                .orElseThrow(() -> new IllegalArgumentException("нет товара: " + dto.productId()));

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setQuantity(dto.quantity());
        item.setPrice(dto.price());
        order.getItems().add(item);
        orderItemRepository.save(item);

        total = total.add(dto.price().multiply(BigDecimal.valueOf(dto.quantity())));
    }

    order.setTotalAmount(total);
    orderRepository.save(order);
    return order.getId();
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE37Test#failedCreateOrderLeavesNoPartialRows
```

- Критерий приёмки:
  - тест зелёный;
  - `createOrder` бросает `IllegalArgumentException` на
    несуществующем productId;
  - после несостоявшегося создания в таблицах `orders` и
    `order_items` не появилось новых строк (native-SELECT).
- Подсказка (не решение): посмотри, какие транзакционные границы
  открывают `save()`-вызовы, пока общая граница вокруг метода не
  объявлена.
