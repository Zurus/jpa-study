package com.example.jpalab.tasks.t44;

import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductStatus;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 44, задание 05 (5/10): bulk delete с условием: purge мёртвых
 * товаров.
 *
 * Составное условие DELETE защищает живые строки: ACTIVE-товар с
 * нулевым остатком остаётся, товар с ненулевым остатком остаётся,
 * статус NULL не входит в IN-список.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK05Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T44-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("productBatchService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'productBatchService'. Создайте @Service com.example.jpalab.service.ProductBatchService "
                    + "в src/main/java (стартовый код — в README и TASK-01 темы 44).", e);
        }
    }

    private Long createProduct(String name, String price, int stock, ProductStatus status) {
        return tx.execute(s -> {
            Product p = new Product();
            p.setName(name);
            p.setPrice(new BigDecimal(price));
            p.setStockQuantity(stock);
            p.setStatus(status);
            return productRepository.save(p).getId();
        });
    }

    private <T> T capture(java.util.function.Supplier<T> action) {
        SqlCapture.start();
        try {
            return action.get();
        } finally {
            SqlCapture.stop();
        }
    }

    private long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    void conditionalBulkDeletePurgesOnlyDeadRows() {
        createProduct("T44-05-P1", "1.00", 0, ProductStatus.INACTIVE);
        createProduct("T44-05-P2", "2.00", 0, ProductStatus.DISCONTINUED);
        createProduct("T44-05-P3", "3.00", 0, ProductStatus.ACTIVE);
        createProduct("T44-05-P4", "4.00", 4, ProductStatus.INACTIVE);
        createProduct("T44-05-P5", "5.00", 0, null);
        Object svc = requireService();

        Integer deleted = capture(() -> TaskTestSupport.<Integer>invoke(svc, "purgeOutOfStock",
                new Class<?>[]{String.class}, "T44-05-%"));
        List<String> sql = SqlCapture.statements();

        assertThat(deleted)
                .as("удалены P1 (0, INACTIVE) и P2 (0, DISCONTINUED)")
                .isEqualTo(2);

        List<String> left = jdbc.query(
                "select name from products where name like 'T44-05-%' order by name",
                (rs, i) -> rs.getString(1));
        assertThat(left)
                .as("выжили P3 (0, ACTIVE), P4 (4, INACTIVE), P5 (0, status NULL)")
                .containsExactly("T44-05-P3", "T44-05-P4", "T44-05-P5");

        assertThat(count(sql, "delete from products"))
                .as("одна batch-операция = одно SQL-выражение delete from products")
                .isEqualTo(1);
    }
}
