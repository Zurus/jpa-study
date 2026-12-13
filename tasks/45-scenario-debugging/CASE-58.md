# Кейс 58. Идемпотентный upsert заказа

- Тема: Идемпотентный upsert (тема 41)
- Difficulty: 8/10
- Сценарий: клиент создаёт заказ с `clientOrderId` (idempotency-
  ключ, UNIQUE-колонка). Сетевые таймауты и ретраи клиента
  повторяют запрос: повторный вызов с тем же `clientOrderId`
  обязан вернуть уже созданный заказ — один заказ в таблице, один
  набор строк, тот же id. Сейчас проверка «уже есть?» отсутствует:
  каждый вызов создаёт новый заказ, и повтор роняет операцию
  нарушением UNIQUE (client_order_id).
- Что нужно сделать: сделай создание заказа идемпотентным по
  `clientOrderId` (upsert: «создай, если нет; верни существующий,
  если есть»). Тест менять нельзя.
- Дефектный стартовый код:
  - `src/main/java/com/example/jpalab/service/ScenarioIdempotentOrderService.java`
  - уже есть выборка: `OrderRepository.findByClientOrderId`

  ```java
  @Transactional
  public Long createOrderIfAbsent(String clientOrderId, List<OrderLine> lines) {
      // Баг: проверки «уже есть?» нет — каждый вызов создаёт
      // НОВЫЙ заказ: повторный запрос с тем же clientOrderId
      // роняет операцию нарушением UNIQUE (client_order_id).
      Order order = Order.builder().clientOrderId(clientOrderId).build();
      for (OrderLine line : lines) {
          OrderItem item = OrderItem.builder()
                  .product(em.getReference(Product.class, line.productId()))
                  .quantity(line.quantity())
                  .price(line.price())
                  .order(order)
                  .build();
          order.getItems().add(item);
      }
      order.setTotalAmount(order.getItems().stream()
              .map(i -> BigDecimal.valueOf(i.getQuantity()).multiply(i.getPrice()))
              .reduce(BigDecimal.ZERO, BigDecimal::add));
      return orderRepository.save(order).getId();
  }
  ```
- Тест для проверки:
  ```bash
  mvn -Dtest=com.example.jpalab.tasks.t45.CASE58Test#repeatedRequestReturnsSameOrder
  ```
- Критерий приёмки:
  - тест зелёный;
  - повторный запрос с тем же `clientOrderId` возвращает тот же id;
  - в таблице ровно один заказ с этим `clientOrderId`;
  - строки заказа не задублированы; totalAmount соответствует
    строкам.
- Подсказка (не решение): идемпотентность строится на проверке
  «уже есть?» по ключу ДО вставки (см. тему 41: upsert по
  внешнему ключу). UNIQUE-ограничение — это страховка от гонок, а
  не замена проверки: ловить `DataIntegrityViolationException` и
  «перечитывать» — допустимо, но начинать надо с `findBy...`.
