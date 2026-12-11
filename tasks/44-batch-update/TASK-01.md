# Задание 01. saveAll() на партию Products

- Тема: Batch update и массовые операции
- Difficulty: 1/10
- Что нужно сделать:
  1. Создайте в `src/main/java` репозиторий
     `com.example.jpalab.repository.ProductBatchRepository` (контракт
     всех 5 bulk-методов — в README темы 44) и сервис
     `com.example.jpalab.service.ProductBatchService` (бин
     `productBatchService`; конструктор: `ProductRepository`,
     `ProductBatchRepository`, `PlatformTransactionManager` — из него
     создайте `TransactionTemplate`; поле `@PersistenceContext
     EntityManager em`) и реализуйте метод
     `List<Long> saveBatch(String prefix, int count)` — batch-вставка
     партии новых товаров:
     - в ОДНОЙ транзакции (`TransactionTemplate`) создайте `count`
       товаров с именами `<prefix>-P1`, `<prefix>-P2`, …,
       `<prefix>-P<count>` (цена 100.00, `stockQuantity` = 5,
       `status` = ACTIVE, без категории) и сохраните их одним
       `productRepository.saveAll(list)`;
     - верните список назначенных id (в порядке списка).
  2. В этом файле объявите (можно с `throw new
     UnsupportedOperationException("TASK-XX")`) и остальные методы
     сервиса — они дописываются в заданиях 02–10 (список — в README).
- Тест вызывает `saveBatch("T44-01", 5)` и проверяет: возвращён
  список из 5 ненулевых различных id; в БД (native-SELECT) ровно 5
  строк `T44-01-P1..P5` с ценой 100.00, остатком 5, статусом ACTIVE,
  `version` = 0 и заполненным `created_at`; в перехваченном SQL
  (SqlCapture) ровно 5 выражений `insert into products`.
- Стартовый код (создать `src/main/java/com/example/jpalab/repository/ProductBatchRepository.java`):

```java
package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;

public interface ProductBatchRepository extends JpaRepository<Product, Long> {

    // Задание 02: переоприцовать всю партию одним запросом.
    @Modifying
    @Query("update Product p set p.price = :price where p.name like :prefix")
    int repriceBatch(String prefix, BigDecimal price);

    // Задание 03: удалить неактивную часть партии.
    @Modifying
    @Query("delete from Product p where p.name like :prefix and p.status = com.example.jpalab.entity.ProductStatus.INACTIVE")
    int deleteInactiveByPrefix(String prefix);

    // Задание 04: bulk update с составным условием.
    @Modifying
    @Query("update Product p set p.price = p.price * :factor where p.name like :prefix and p.status = com.example.jpalab.entity.ProductStatus.ACTIVE and p.stockQuantity >= :minStock")
    int discountEligible(String prefix, BigDecimal factor, int minStock);

    // Задание 05: bulk delete с составным условием.
    @Modifying
    @Query("delete from Product p where p.name like :prefix and p.stockQuantity = 0 and p.status in (com.example.jpalab.entity.ProductStatus.INACTIVE, com.example.jpalab.entity.ProductStatus.DISCONTINUED)")
    int purgeOutOfStock(String prefix);

    // Задание 10: «исправляющая» партия по старой цене.
    @Modifying
    @Query("update Product p set p.stockQuantity = p.stockQuantity + 1 where p.name like :prefix and p.price = :oldPrice")
    int touchOldPrices(String prefix, BigDecimal oldPrice);
}
```

- Стартовый код (создать `src/main/java/com/example/jpalab/service/ProductBatchService.java`):

```java
package com.example.jpalab.service;

import com.example.jpalab.repository.ProductBatchRepository;
import com.example.jpalab.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service("productBatchService")
public class ProductBatchService {

    @PersistenceContext
    private EntityManager em;

    private final ProductRepository productRepository;
    private final ProductBatchRepository batchRepository;
    private final TransactionTemplate tx;

    public ProductBatchService(ProductRepository productRepository,
                               ProductBatchRepository batchRepository,
                               PlatformTransactionManager transactionManager) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /** Задание 01: batch-вставка партии новых товаров. */
    public List<Long> saveBatch(String prefix, int count) {
        // TODO: одна транзакция: count товаров <prefix>-P1..P<count>
        //       (цена 100.00, stockQuantity 5, status ACTIVE) —
        //       saveAll; вернуть список назначенных id.
        throw new UnsupportedOperationException("TASK-01");
    }

    /** Задание 02. */
    public int repriceAll(String prefix, BigDecimal newPrice) {
        throw new UnsupportedOperationException("TASK-02");
    }

    /** Задание 03. */
    public int removeInactive(String prefix) {
        throw new UnsupportedOperationException("TASK-03");
    }

    /** Задание 04. */
    public int discountEligible(String prefix, BigDecimal factor, int minStock) {
        throw new UnsupportedOperationException("TASK-04");
    }

    /** Задание 05. */
    public int purgeOutOfStock(String prefix) {
        throw new UnsupportedOperationException("TASK-05");
    }

    /** Задание 06. */
    public Map<String, Object> saveBatchWithFailure(String prefix, int count, int badIndex) {
        throw new UnsupportedOperationException("TASK-06");
    }

    /** Задание 07. */
    public Map<String, Object> clearAfterBulk(String prefix) {
        throw new UnsupportedOperationException("TASK-07");
    }

    /** Задание 08. */
    public Map<String, Object> versionAfterBulk(String prefix, int perRowCount) {
        throw new UnsupportedOperationException("TASK-08");
    }

    /** Задание 09. */
    public Map<String, Object> auditingAfterBulk(String prefix) {
        throw new UnsupportedOperationException("TASK-09");
    }

    /** Задание 10. */
    public Map<String, Object> staleBatchTrap(String prefix) {
        throw new UnsupportedOperationException("TASK-10");
    }
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t44.TASK01Test#saveAllPersistsWholeBatchWithIds
```

- Критерий приёмки:
  - тест зелёный;
  - `saveBatch("T44-01", 5)` вернул 5 ненулевых различных id;
  - в БД (native-SELECT) 5 строк партии: цена 100.00, остаток 5,
    статус ACTIVE, `version` = 0, `created_at` заполнен;
  - в SQL-логе (SqlCapture вокруг вызова) ровно 5 выражений
    `insert into products` и ни одного UPDATE/DELETE.
- Подсказка (не решение):
  `saveAll` — это persist каждой сущности списка; id у `Product`
  (IDENTITY) появляются сразу при сохранении, так что вернуть их можно
  прямо из результата `saveAll`.
