# Задание 02. Повторное создание Order с тем же idempotency key

- Тема: Идемпотентные операции БД
- Difficulty: 2/10
- Что нужно сделать:
  1. В сервисе `IdempotentOperationsService` добавьте метод
     `Map<String, Object> createOrderByKeyReport(String clientOrderId, Long productId, int quantity)`
     — операция «создай заказ по idempotency key, если его ещё нет»:
     - одна транзакция;
     - idempotency key — UNIQUE-колонка `Order.clientOrderId`
       (стартовый код темы: поле уже добавлено в сущность,
       готовый derived-запрос `OrderRepository#findByClientOrderId(String)`);
     - если заказ с этим ключом СУЩЕСТВУЕТ: ничего не создавать — ни
       заказа, ни элементов — и вернуть существующий;
     - если заказа нет: создать Order (`status = NEW` — значение по
       умолчанию, `clientOrderId = clientOrderId`), добавить в него
       ОДИН OrderItem (товар productId, `quantity`,
       `price = Product.price` на момент создания) и установить
       `totalAmount = price * quantity`;
     - товар загружайте по productId (он существует — тест создаёт).
     - метод возвращает отчёт, а не выбрасывает исключение.
- Стартовый код (добавить в `IdempotentOperationsService`):

```java
    /**
     * Задание 02: создать заказ по idempotency key (get-or-create).
     * <ul>
     *   <li>{@code created} (Boolean) — true, если создан новый заказ;
     *       false, если заказ с этим ключом уже существовал;</li>
     *   <li>{@code orderId} (Long) — id заказа (при повторе — существующий);</li>
     *   <li>{@code orderRowCount} (Long) — количество заказов с этим ключом
     *       (0 или 1 — UNIQUE-ограничение);</li>
     *   <li>{@code itemCount} (Long) — количество элементов ЭТОГО заказа
     *       (при повторе не растёт).</li>
     * </ul>
     */
    public Map<String, Object> createOrderByKeyReport(String clientOrderId,
                                                      Long productId, int quantity) {
        // TODO: одна транзакция: findByClientOrderId(clientOrderId) — есть
        //       -> вернуть его (created=false); нет -> Order (status NEW,
        //       clientOrderId, один OrderItem: product/quantity/price) +
        //       totalAmount = price * quantity -> отчёт.
        throw new UnsupportedOperationException("TASK-02");
    }
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t41.TASK02Test#repeatCreateOrderWithSameKeyReturnsSameOrder
```

- Критерий приёмки:
  - тест зелёный;
  - товар с ценой 5.00, `createOrderByKeyReport("T41-02-order", id, 2)`:
    первый вызов → `created = true`, `orderRowCount = 1`, `itemCount = 1`;
    в БД `total_amount = 10.00` (5.00 × 2), `status = 'NEW'`;
  - повторный вызов с тем же ключом → `created = false`, тот же
    `orderId`, `orderRowCount = 1`, `itemCount = 1` — дубликаты заказа
    и его элементов не появляются.
- Подсказка (не решение):
  - элементы заказа — `Order.items` (маппинг темы 37): элемент
    принадлежит заказу через `OrderItem.order` и ссылаётся на товар
    через `OrderItem.product` (обе ссылки обязательные);
  - `itemCount` считайте по элементам возвращаемого заказа — при
    корректном get-or-create повтор не добавляет элементы;
  - `totalAmount` — значение из `Product.price` НА МОМЕНТ создания
    (снимок цены, как в теме 37).
