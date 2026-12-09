# Задание 01. Конфликт при одновременном обновлении Product

- Тема: Optimistic retry и идемпотентность
- Difficulty: 1/10
- Что нужно сделать:
  1. В `src/main/java/com/example/jpalab/service/OptimisticRetryService.java`
     создайте сервис (имя бина — `optimisticRetryService`) по
     стартовому коду ниже.
  2. Добавьте метод задания: детерминированная симуляция гонки двух
     обновлений одного товара (аргументы — id товара, цена
     «победителя», цена «проигравшего»). Сначала «читатель» забирает
     копию товара в версии v0 (отдельная транзакция). Затем
     «победитель» в своей транзакции ставит свою цену и коммитит
     (v0 -> v1). Затем «проигравший» сохраняет свою устаревшую копию
     со своей ценой — сохранение должно отклониться версионным
     конфликтом (`OptimisticLockingFailureException`, перехватывается
     внутри метода). После — свежее чтение финального состояния.
     Метод возвращает отчёт, а не выбрасывает исключение.
- Стартовый код:

```java
package com.example.jpalab.service;

import com.example.jpalab.repository.IdempotencyRecordRepository;
import com.example.jpalab.repository.OperationLogRepository;
import com.example.jpalab.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Map;

@Service("optimisticRetryService")
public class OptimisticRetryService {

    @PersistenceContext
    private EntityManager em;

    private final ProductRepository productRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final OperationLogRepository operationLogRepository;
    private final TransactionTemplate tx;

    public OptimisticRetryService(ProductRepository productRepository,
                                  IdempotencyRecordRepository idempotencyRecordRepository,
                                  OperationLogRepository operationLogRepository,
                                  PlatformTransactionManager transactionManager) {
        this.productRepository = productRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.operationLogRepository = operationLogRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /**
     * Симуляция гонки «читатель -> победитель -> проигравший»:
     * <ul>
     *   <li>{@code loserCaught} (Boolean) — сохранение устаревшей
     *       копии проигравшим отклонено версионным конфликтом;</li>
     *   <li>{@code finalPrice} (BigDecimal) — цена в БД после всего
     *       сценария (ожидается цена победителя);</li>
     *   <li>{@code finalVersion} (Long) — итоговая version (поднята
     *       ровно один раз — победителем);</li>
     *   <li>{@code loserPriceIgnored} (Boolean) — цена проигравшего в
     *       БД не попала.</li>
     * </ul>
     */
    public Map<String, Object> conflictReport(Long id, BigDecimal winnerPrice,
                                              BigDecimal loserPrice) {
        // TODO: 1) tx: load -> копия v0 (detached);
        //       2) tx: winner — новая загрузка, price = winnerPrice, save;
        //       3) tx: loser — сохранить устаревшую копию с loserPrice,
        //          конфликт перехватить;
        //       4) свежее чтение цены/версии, собрать отчёт.
        throw new UnsupportedOperationException("TASK-01");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t39.TASK01Test#simultaneousUpdateCausesConflict
```

- Критерий приёмки:
  - тест зелёный;
  - отчёт: `loserCaught = true`, `finalPrice = 20.00` (цена
    победителя), `finalVersion = 1`, `loserPriceIgnored = true`
    (30.00 не попало в БД);
  - в БД (native-SELECT) `price = 20.00`, `version = 1`.
- Подсказка (не решение):
  - «устаревание» копии создаётся самим порядком транзакций: копия
    v0 берётся ДО коммита победителя, и при сохранении её
    версионный UPDATE уже не находит строку с `version = 0`;
  - конфликт бросает Hibernate на commit/flush — ловить его нужно
    вокруг `save`, а не внутри.
