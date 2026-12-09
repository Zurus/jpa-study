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
 * Тема 39, задание 01 (1/10): конфликт при одновременном обновлении
 * Product. «Читатель» забрал копию на версии v0; «победитель» успел
 * закоммитить первым (v0 -> v1); сохранение устаревшей копии «проигравшим»
 * отклоняется — {@code WHERE version = v0} не совпало — и состояние
 * победителя сохраняется.
 */
@SpringBootTest
class TASK01Test {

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
    void simultaneousUpdateCausesConflict() {
        Long id = createProduct("T39-01-widget", "10.00", 0);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "conflictReport",
                new Class<?>[]{Long.class, BigDecimal.class, BigDecimal.class},
                id, new BigDecimal("20.00"), new BigDecimal("30.00"));

        assertThat(report).as("conflictReport должна вернуть Map с ключами "
                + "loserCaught / finalPrice / finalVersion / loserPriceIgnored").isNotNull();
        assertThat(report.get("loserCaught"))
                .as("сохранение устаревшей копии проигравшим отклонено (версионный конфликт)")
                .isEqualTo(true);
        assertThat((BigDecimal) report.get("finalPrice"))
                .as("ценой в БД осталась цена победителя").isEqualByComparingTo("20.00");
        assertThat(asLong(report.get("finalVersion")))
                .as("version поднялась ровно один раз — победителем").isEqualTo(1L);
        assertThat(report.get("loserPriceIgnored"))
                .as("цена проигравшего (30.00) не попала в БД").isEqualTo(true);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select price from products where id = ?",
                BigDecimal.class, id)).as("price = 20.00 (победитель)").isEqualByComparingTo("20.00");
        assertThat(jdbc.queryForObject("select version from products where id = ?",
                Long.class, id)).as("version = 1").isEqualTo(1L);
    }
}
