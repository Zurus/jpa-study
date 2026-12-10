# Задание 01. Простое резервирование остатка

- Тема: Пессимистичная блокировка: reserve stock
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте сервис по стартовому коду ниже:
     `src/main/java/com/example/jpalab/service/StockReserveService.java`
     (бин — `stockReserveService`).
  2. Добавьте в `ProductRepository` метод блокирующей выборки по id —
     стартовая сигнатура:

     ```java
     // TODO: задание 40/01 — блокирующая выборка товара по id для
     // резервирования (PESSIMISTIC_WRITE; строка заблокирована до конца
     // транзакции вызывающего).
     Optional<Product> findForReserve(Long id);
     ```

     Сами по себе имена `findForReserve`/`findReserveRead` выводимыми
     (derived) запросами НЕ являются — запрос (JPQL) и режим блокировки
     дописываете вы.
  3. Реализуйте метод `reserveReport(Long id, int qty)` — операция
     «зарезервировать qty единиц остатка товара id»:
     - одна транзакция (в стартовом сервисе уже есть `TransactionTemplate`);
     - читать строку только блокирующей выборкой (PESSIMISTIC_WRITE),
       не обычным `findById` — check-then-act («остаток >= qty? → минус
       qty») выполняется над заблокированной строкой;
     - если остатка хватает: уменьшить `stockQuantity` на qty, коммит;
     - если не хватает: ничего не менять, коммитить нечего.
     - метод возвращает отчёт, а не выбрасывает исключение.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

/**
 * Тема 40: резервирование остатка склада (reserve stock) над строками,
 * заблокированными PESSIMISTIC_WRITE.
 */
@Service("stockReserveService")
public class StockReserveService {

    private final ProductRepository productRepository;
    private final TransactionTemplate tx;

    public StockReserveService(ProductRepository productRepository,
                               PlatformTransactionManager transactionManager) {
        this.productRepository = productRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Задание 01: зарезервировать qty единиц остатка товара id.
     * <ul>
     *   <li>{@code reserved} (Boolean) — бронь выполнена (true) либо
     *       отклонена, потому что остатка не хватило (false);</li>
     *   <li>{@code stockAfter} (Long) — остаток после операции
     *       (старый остаток минус qty при успехе; прежний остаток
     *       при отказе).</li>
     * </ul>
     */
    public Map<String, Object> reserveReport(Long id, int qty) {
        // TODO: одна транзакция: findForReserve(id) (PESSIMISTIC_WRITE)
        //       -> проверка остатка -> stock -= qty (если хватает) -> отчёт.
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t40.TASK01Test#simpleReserveDecrementsStock
```

- Критерий приёмки:
  - тест зелёный;
  - товар с остатком 10: `reserveReport(id, 3)` → отчёт
    `reserved = true`, `stockAfter = 7`; в БД (native-SELECT) остаток 7;
  - повторный `reserveReport(id, 4)` → `reserved = true`,
    `stockAfter = 3`; в БД остаток 3.
- Подсказка (не решение):
  - `Product.stockQuantity` ограничен `@PositiveOrZero` (тема 12):
    проверка «остаток >= qty» должна происходить в памяти, до flush;
  - строку читают блокирующей выборкой, а не `findById` — это и есть
    разница между «резервированием» и «обновлением» (проверяется в
    задании 04, но закладывайте форму сразу).
