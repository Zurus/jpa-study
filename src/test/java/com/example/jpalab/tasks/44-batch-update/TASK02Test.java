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
 * Тема 44, задание 02 (2/10): bulk update цен всей партии одним
 * запросом.
 *
 * Переоприцовка партии — одно JPQL-выражение на N строк: в SQL-логе
 * ровно один update products, а не N построчных; строки вне партии
 * (другой префикс) не затрагиваются.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK02Test {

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
    void bulkUpdateChangesWholeBatchInOneStatement() {
        createProduct("T44-02-P1", "10.00", 1, ProductStatus.ACTIVE);
        createProduct("T44-02-P2", "20.00", 1, ProductStatus.ACTIVE);
        createProduct("T44-02-P3", "30.00", 1, ProductStatus.ACTIVE);
        createProduct("T44-02-P4", "40.00", 1, ProductStatus.ACTIVE);
        createProduct("T44-02X", "1.00", 1, ProductStatus.ACTIVE);
        Object svc = requireService();

        Integer affected = capture(() -> TaskTestSupport.<Integer>invoke(svc, "repriceAll",
                new Class<?>[]{String.class, BigDecimal.class},
                "T44-02-%", new BigDecimal("99.99")));
        List<String> sql = SqlCapture.statements();

        assertThat(affected).as("bulk UPDATE затронул всю партию (4 строки)").isEqualTo(4);

        List<BigDecimal> prices = jdbc.query(
                "select price from products where name like 'T44-02-P%' order by name",
                (rs, i) -> rs.getBigDecimal(1));
        assertThat(prices).as("все 4 товара партии переоприцованы").hasSize(4)
                .allSatisfy(p -> assertThat(p).isEqualByComparingTo("99.99"));

        BigDecimal outside = jdbc.queryForObject(
                "select price from products where name = 'T44-02X'", BigDecimal.class);
        assertThat(outside).as("товар вне партии (чужой префикс) не тронут")
                .isEqualByComparingTo("1.00");

        assertThat(count(sql, "update products"))
                .as("одна batch-операция = одно SQL-выражение update products")
                .isEqualTo(1);
    }
}
