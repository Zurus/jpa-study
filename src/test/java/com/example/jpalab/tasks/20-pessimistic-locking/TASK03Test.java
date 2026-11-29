package com.example.jpalab.tasks.t20;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 20, задание 03. Доказательство уровня блокировки: сессия знает,
 * в каком режиме загружена сущность. {@code Session.getLockMode(entity)}
 * внутри транзакции:
 * - PESSIMISTIC_WRITE для findByNamePessimisticWrite (задание 01);
 * - PESSIMISTIC_READ для findByNamePessimisticRead (задание 02);
 * - OPTIMISTIC — контрольный: обычный findById без @Lock.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у репозитория нет методов с блокировкой.
 */
@SpringBootTest
class TASK03Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    private Product seedProduct(String name, BigDecimal price, int stock) {
        return tx.execute(status -> {
            Product p = new Product();
            p.setName(name);
            p.setPrice(price);
            p.setStockQuantity(stock);
            return productRepository.save(p);
        });
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> {
            productRepository.deleteAll();
            categoryRepository.deleteAll();
        });
    }

    @Test
    void sessionReportsPessimisticModesForLockedFinds() {
        Product p = seedProduct("T20-03 P", new BigDecimal("10.00"), 10);

        LockModeType writeMode = tx.execute(status -> {
            Optional<Product> byWriteOpt = TaskTestSupport.invoke(productRepository,
                    "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-03 P");
            Product byWrite = byWriteOpt.orElseThrow();
            return entityManager.unwrap(Session.class).getLockMode(byWrite);
        });
        assertThat(writeMode)
                .as("режим загрузки через findByNamePessimisticWrite")
                .isEqualTo(LockModeType.PESSIMISTIC_WRITE);

        LockModeType readMode = tx.execute(status -> {
            Optional<Product> byReadOpt = TaskTestSupport.invoke(productRepository,
                    "findByNamePessimisticRead", new Class<?>[]{String.class}, "T20-03 P");
            Product byRead = byReadOpt.orElseThrow();
            return entityManager.unwrap(Session.class).getLockMode(byRead);
        });
        assertThat(readMode)
                .as("режим загрузки через findByNamePessimisticRead")
                .isEqualTo(LockModeType.PESSIMISTIC_READ);

        LockModeType plainMode = tx.execute(status -> {
            Product plain = productRepository.findById(p.getId()).orElseThrow();
            return entityManager.unwrap(Session.class).getLockMode(plain);
        });
        assertThat(plainMode)
                .as("обычный findById без @Lock — оптимистичный режим (контроль)")
                .isEqualTo(LockModeType.OPTIMISTIC);
    }
}
