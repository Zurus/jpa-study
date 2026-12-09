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
 * Тема 39, задание 04 (4/10): лимит повторных попыток. «Горячая» строка:
 * перед КАЖДЫМ attempt конкурент успевает закоммитить своё обновление
 * (+1.00 к цене), поэтому каждая попытка терпит конфликт. Метод обязан
 * остановиться ровно на maxAttempts попытках — без бесконечного цикла —
 * и вернуть отчёт об истощении, а не выбросить исключение.
 */
@SpringBootTest
class TASK04Test {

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
    void retryStopsAtMaxAttempts() {
        Long id = createProduct("T39-04-widget", "10.00", 0);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "boundedRetryReport",
                new Class<?>[]{Long.class, int.class, BigDecimal.class},
                id, 3, new BigDecimal("5.00"));

        assertThat(report).as("boundedRetryReport должна вернуть Map с ключами "
                + "attempts / succeeded / exhausted / finalPrice / finalVersion").isNotNull();
        assertThat(asLong(report.get("attempts")))
                .as("делано ровно maxAttempts попыток — больше метод не должен пробовать")
                .isEqualTo(3L);
        assertThat(report.get("succeeded"))
                .as("ни одна попытка не успела закоммитить (конкурент быстрее каждой)").isEqualTo(false);
        assertThat(report.get("exhausted"))
                .as("лимит истощён — метод честно об этом сообщает").isEqualTo(true);
        assertThat((BigDecimal) report.get("finalPrice"))
                .as("цена = 10.00 + 3 конкурентных повышения по 1.00 (дельта 5.00 не попала)")
                .isEqualByComparingTo("13.00");
        assertThat(asLong(report.get("finalVersion")))
                .as("version поднята 3 раза — каждым конкурентом").isEqualTo(3L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select price from products where id = ?",
                BigDecimal.class, id)).as("price = 13.00").isEqualByComparingTo("13.00");
        assertThat(jdbc.queryForObject("select version from products where id = ?",
                Long.class, id)).as("version = 3").isEqualTo(3L);
    }
}
