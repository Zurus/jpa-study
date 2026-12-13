# Кейс 24. LAZY-коллекция вне транзакции

- Тема: Collections: LAZY, initialization and modification (тема 24)
- Difficulty: 4/10
- Сценарий: `ScenarioOrderItemsService.orderItemQuantities` возвращает
  количества товаров в элементах заказа. Коллекция `Order.items`
  ленивая (LAZY) и читается только в рамках открытой сессии/транзакции.
  Сейчас заказ загружается отдельным (мгновенно завершающимся) вызовом
  репозитория, а коллекция элементов вычитывается ПОСЛЕ его
  завершения — вне сессии: `LazyInitializationException`.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioOrderItemsService.java`)
  и исправь его, чтобы коллекция читалась внутри открытой транзакции.
  Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioOrderItemsService.java`):

```java
public List<Integer> orderItemQuantities(Long orderId) {
    // Заказ загружается своим собственным (мгновенно завершающимся) вызовом репозитория.
    Order order = orderRepository.findById(orderId).orElseThrow();

    List<Integer> quantities = new ArrayList<>();
    // Коллекция items ленивая: после завершения вызова findById сессии больше нет.
    for (OrderItem item : order.getItems()) {
        quantities.add(item.getQuantity());
    }
    return quantities;
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE24Test#orderItemsAreReadable
```

- Критерий приёмки:
  - тест зелёный;
  - количества элементов заказа читаются без ошибки и совпадают с
    фикстурой (2 и 3).
- Подсказка (не решение): LAZY-коллекция инициализируется в момент
  первого обращения — обеспечь, чтобы в этот момент жила открытая
  сессия (транзакция).
