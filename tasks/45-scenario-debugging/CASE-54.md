# Кейс 54. Целостность агрегата: CANCELLED заказ

- Тема: Aggregate consistency с CANCELLED заказом (тема 37)
- Difficulty: 4/10
- Сценарий: заказ — агрегат с инвариантом предметной области:
  после отмены (статус CANCELLED) заказ неизменяем. Попытка
  добавить элемент в CANCELLED-заказ (и пересчитать его
  totalAmount) должна быть отклонена — исключением
  `IllegalStateException`; строка заказа и её элементы в БД не
  должны меняться («отменён = заморожен»). Сейчас статус не
  проверяется: в отменённый заказ элемент добавляется, totalAmount
  пересчитывается.
- Что нужно сделать: отклоняй изменение CANCELLED-заказа до любых
  записей. Тест менять нельзя.
- Дефектный стартовый код:
  - `src/main/java/com/example/jpalab/service/ScenarioCancelledOrderService.java`

  ```java
  @Transactional
  public void addOrderItem(Long orderId, Long productId, int quantity, BigDecimal price) {
      Order order = orderRepository.findById(orderId)
              .orElseThrow(() -> new IllegalStateException("нет заказа: " + orderId));
      // Баг: статус заказа не проверяется: в отменённый
      // (CANCELLED) заказ элемент добавляется, totalAmount
      // пересчитывается — инвариант «отменён = заморожен»
      // нарушается.
      OrderItem item = OrderItem.builder()
              .product(em.getReference(Product.class, productId))
              .quantity(quantity)
              .price(price)
              .order(order)
              .build();
      order.getItems().add(item);
      recalculateTotal(order);
  }
  ```
- Тест для проверки:
  ```bash
  mvn -Dtest=com.example.jpalab.tasks.t45.CASE54Test#cancelledOrderIsImmutable
  ```
- Критерий приёмки:
  - тест зелёный;
  - попытка добавить элемент в CANCELLED-заказ роняется
    `IllegalStateException`;
  - число элементов заказа и totalAmount не изменились;
  - статус заказа остался CANCELLED.
- Подсказка (не решение): правила предметной области проверяются в
  начале операции ДО любых изменений агрегата — тогда транзакция
  откатывается «чистой», и в БД ничего не меняется (см. тему 37,
  статусный инвариант заказа).
