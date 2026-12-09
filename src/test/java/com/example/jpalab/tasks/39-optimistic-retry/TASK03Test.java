package com.example.jpalab.tasks.t39;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 39, задание 03 (3/10): reload и retry. Операция — относительное
 * изменение (stock += delta, read-modify-write). Первая попытка идёт от
 * устаревшей копии и терпит версионный конфликт; корректный retry —
 * заново загрузить актуальное состояние и НАНОВО применит дельту к нему.
 * Итог: дельта учтена ровно один раз, как будто конфликта не было.
 */
@SpringBootTest
class TASK03Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from operation_logs");
        jdbc.update("delete from idempotency_records");
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T39-%')");
        jdbc.update("delete from products where name like 'T39-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("optimisticRetryService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'optimisticRetryService'. Создайте @Service "
                    + "com.example.jpalab.service.OptimisticRetryService в src/main/java "
                    + "(стартовый код — в README и TASK-01 темы 39).", e);
        }
    }

    private Long createProduct(String name, String price, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(new BigDecimal(price));
        p.setStockQuantity(stock);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void reloadAndReapplyDeltaSucceedsOnRetry() {
        Long id = createProduct("T39-03-widget", "10.00", 50);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "reloadAndRetryReport",
                new Class<?>[]{Long.class, int.class},
                id, 7);

        assertThat(report).as("reloadAndRetryReport должна вернуть Map с ключами "
                + "attempts / conflictSeen / finalStock / finalVersion").isNotNull();
        assertThat(report.get("conflictSeen"))
                .as("первая попытка (устаревшая копия) завершилась конфликтом")
                .isEqualTo(true);
        assertThat(asLong(report.get("attempts")))
                .as("всего попыток — 2: одна с конфликтом и одна успешная").isEqualTo(2L);
        assertThat(asLong(report.get("finalStock")))
                .as("дельта +7 учтена ровно один раз: 50 + 7").isEqualTo(57L);
        assertThat(asLong(report.get("finalVersion")))
                .as("version: победитель поднял v0 -> v1, успешная попытка v1 -> v2")
                .isEqualTo(2L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select stock_quantity from products where id = ?",
                Integer.class, id)).as("stock = 57").isEqualTo(57);
        assertThat(jdbc.queryForObject("select version from products where id = ?",
                Long.class, id)).as("version = 2").isEqualTo(2L);
    }
}
