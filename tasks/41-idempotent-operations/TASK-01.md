# Задание 01. Повторное создание Product с тем же idempotency key

- Тема: Идемпотентные операции БД
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте сервис по стартовому коду ниже:
     `src/main/java/com/example/jpalab/service/IdempotentOperationsService.java`
     (бин — `idempotentOperationsService`).
  2. Реализуйте метод
     `Map<String, Object> createProductByKeyReport(String sku, String name, String price)`
     — операция «создай товар по idempotency key, если его ещё нет»:
     - одна транзакция (в стартовом сервисе уже есть `TransactionTemplate`);
     - idempotency key — UNIQUE-колонка `Product.externalSku`
       (стартовый код темы: поле уже добавлено в сущность,
       готовый derived-запрос `ProductRepository#findByExternalSku(String)`);
     - если строка с этим ключом СУЩЕСТВУЕТ: ничего не создавать и
       НЕ МЕНЯТЬ существующую строку (повтор — не update, только
       возвращение существующего; update-сторона — задание 03);
     - если строки нет: создать товар (name, price из аргументов,
       `externalSku = sku`), сохранить и вернуть его.
     - метод возвращает отчёт, а не выбрасывает исключение.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

/**
 * Тема 41: идемпотентные операции БД поверх idempotency key
 * (UNIQUE-колонки Product.external_sku / Order.client_order_id).
 *
 * Дедупликацию гарантирует строка БД с уникальным ключом;
 * get-or-check в приложении — только «вернуть существующее без ошибки».
 */
@Service("idempotentOperationsService")
public class IdempotentOperationsService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final TransactionTemplate tx;

    public IdempotentOperationsService(ProductRepository productRepository,
                                       OrderRepository orderRepository,
                                       PlatformTransactionManager transactionManager) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Задание 01: создать товар по idempotency key (get-or-create).
     * <ul>
     *   <li>{@code created} (Boolean) — true, если метод создал новую
     *       строку; false, если строка с этим ключом уже существовала;</li>
     *   <li>{@code productId} (Long) — id строки (при повторе — id
     *       существующей);</li>
     *   <li>{@code skuRowCount} (Long) — количество строк с этим ключом
     *       (0 или 1 — UNIQUE-ограничение).</li>
     * </ul>
     * Повторный вызов с тем же ключом существующую строку не меняет.
     */
    public Map<String, Object> createProductByKeyReport(String sku, String name,
                                                        String price) {
        // TODO: одна транзакция: findByExternalSku(sku) — есть -> вернуть
        //       её (created=false, без изменений); нет -> создать
        //       (externalSku = sku, name, price из аргументов) -> отчёт.
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t41.TASK01Test#repeatCreateWithSameKeyReturnsSameRow
```

- Критерий приёмки:
  - тест зелёный;
  - первый вызов `createProductByKeyReport("T41-01-sku", "T41-01-widget", "10.00")`
    → `created = true`, `skuRowCount = 1`;
  - повторный вызов с тем же ключом, но ДРУГИМИ name/price
    (`"T41-01-widget-2"`, `"99.00"`) → `created = false`, тот же
    `productId`, `skuRowCount = 1`; в БД (native-SELECT) имя и цена
    остались от ПЕРВОГО вызова (повтор — не update).
- Подсказка (не решение):
  - `findByExternalSku` возвращает `Optional`: ответвление «есть / нет»
    — это и есть вся get-or-create-логика;
  - повторный вызов не должен касаться существующей строки: без
    `setName`/`setPrice` Hibernate ничего не запишет;
  - UNIQUE-ограничение здесь — страховка, которую вы проверите
    в задании 04; сейчас вы полагаетесь на проверку «есть ли строка».
