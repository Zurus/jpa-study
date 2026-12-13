# Кейс 39. Optimistic retry с дублированием

- Тема: Optimistic retry и идемпотентность (тема 39)
- Difficulty: 9/10
- Сценарий: разовая скидка на товар, клиент повторяет запрос
  (таймаут/версионный конфликт) с тем же idempotency-ключом.
  Контракт: операция идемпотентна по ключу — повторный вызов
  с тем же ключом НЕ применяет скидку повторно (100.00 → 90.00,
  а не 81.00) и НЕ дублирует запись журнала operation_logs
  (ровно одна строка, а не две). Сейчас операция без контроля
  ключа: повторный вызов применяет скидку «поверх» и дублирует
  запись журнала.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioDiscountService.java`)
  и исправь его, чтобы повторный вызов с тем же ключом был no-op:
  используй готовую инфраструктуру `idempotency_records`
  (UNIQUE по `op_key`). Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioDiscountService.java`):

```java
@Transactional
public void applyDiscount(String idempotencyKey, Long productId, int percent) {
    Product product = em.find(Product.class, productId);
    if (product == null) {
        throw new IllegalStateException("нет товара: " + productId);
    }
    BigDecimal factor = BigDecimal.valueOf(100 - percent).movePointLeft(2);
    product.setPrice(product.getPrice().multiply(factor));

    // «Побочный эффект» — запись журнала операции.
    operationLogRepository.save(new OperationLog(productId, "DISCOUNT", percent));
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE39Test#retriedDiscountIsAppliedOnce
```

- Критерий приёмки:
  - тест зелёный;
  - после двух вызовов с одним ключом цена = 90.00 (скидка применена
    один раз);
  - в `operation_logs` ровно одна строка для товара (native-SELECT).
- Подсказка (не решение): ключ приходит в метод параметром, но нигде
  в теле не используется — это как раз та точка, где нужно проверять
  повтор и фиксировать выполнение.
