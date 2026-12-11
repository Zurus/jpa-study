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
 * Тема 44, задание 04 (4/10): bulk update с условием: скидка по
 * составному фильтру.
 *
 * Условие batch-операции задаёт её ГРАНИЦУ: порог остатка включителен
 * (>=), статус — часть фильтра; строки чуть ниже порога и не того
 * статуса не трогаются.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK04Test {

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
    void conditionalBulkUpdatesOnlyEligibleRows() {
        createProduct("T44-04-P1", "100.00", 10, ProductStatus.ACTIVE);
        createProduct("T44-04-P2", "100.00", 5, ProductStatus.ACTIVE);
        createProduct("T44-04-P3", "100.00", 4, ProductStatus.ACTIVE);
        createProduct("T44-04-P4", "100.00", 10, ProductStatus.INACTIVE);
        createProduct("T44-04-P5", "200.00", 10, ProductStatus.ACTIVE);
        Object svc = requireService();

        Integer affected = capture(() -> TaskTestSupport.<Integer>invoke(svc, "discountEligible",
                new Class<?>[]{String.class, BigDecimal.class, int.class},
                "T44-04-%", new BigDecimal("0.90"), 5));
        List<String> sql = SqlCapture.statements();

        assertThat(affected).as("скидка применена к P1, P2 (граница включена) и P5").isEqualTo(3);
        List<BigDecimal> prices = jdbc.query(
                "select price from products where name like 'T44-04-%' order by name",
                (rs, i) -> rs.getBigDecimal(1));
        assertThat(prices).as("партия целиком").hasSize(5);
        assertThat(prices.get(0)).as("P1: 100.00 * 0.90").isEqualByComparingTo("90.00");
        assertThat(prices.get(1)).as("P2: остаток 5 = граница, включена").isEqualByComparingTo("90.00");
        assertThat(prices.get(2)).as("P3: остаток 4 — ниже порога, не тронут").isEqualByComparingTo("100.00");
        assertThat(prices.get(3)).as("P4: INACTIVE — не тронут").isEqualByComparingTo("100.00");
        assertThat(prices.get(4)).as("P5: 200.00 * 0.90").isEqualByComparingTo("180.00");

        assertThat(count(sql, "update products"))
                .as("одна batch-операция = одно SQL-выражение update products")
                .isEqualTo(1);
    }
}
