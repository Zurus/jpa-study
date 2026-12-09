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
 * Тема 39, задание 08 (8/10): конфликт при обновлении НЕСКОЛЬКИХ
 * Product в одной транзакции. Попытка обновляет A и B от устаревших
 * копий; конкурент успевает поднять версию только B — и весь attempt
 * откатывается целиком: изменение A, которое само по себе не конфликтовало,
 * тоже теряется (атомарность). Retry обязан заново загрузить и
 * пере-применить ОБА изменения, а не только конфликтующее.
 */
@SpringBootTest
class TASK08Test {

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
    void multiProductConflictRollsBackWholeTransaction() {
        Long aId = createProduct("T39-08-alpha", "10.00", 0);
        Long bId = createProduct("T39-08-beta", "20.00", 0);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "multiProductConflictReport",
                new Class<?>[]{Long.class, Long.class, BigDecimal.class, BigDecimal.class},
                aId, bId, new BigDecimal("55.55"), new BigDecimal("66.66"));

        assertThat(report).as("multiProductConflictReport должна вернуть Map с ключами "
                + "firstAttemptRolledBack / priceAApplied / priceBApplied / "
                + "finalVersionA / finalVersionB").isNotNull();
        assertThat(report.get("firstAttemptRolledBack"))
                .as("первая попытка откатилась целиком — вместе с непострадавшим A")
                .isEqualTo(true);
        assertThat(report.get("priceAApplied"))
                .as("после retry цена A применена (55.55)").isEqualTo(true);
        assertThat(report.get("priceBApplied"))
                .as("после retry цена B применена (66.66)").isEqualTo(true);
        assertThat(asLong(report.get("finalVersionA")))
                .as("у A version поднялась один раз — только retry (конкурент A не трогал)")
                .isEqualTo(1L);
        assertThat(asLong(report.get("finalVersionB")))
                .as("у B version поднялась два раза: конкурент и retry")
                .isEqualTo(2L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select price from products where id = ?",
                BigDecimal.class, aId)).as("цена A = 55.55").isEqualByComparingTo("55.55");
        assertThat(jdbc.queryForObject("select price from products where id = ?",
                BigDecimal.class, bId)).as("цена B = 66.66").isEqualByComparingTo("66.66");
        assertThat(jdbc.queryForObject("select version from products where id = ?",
                Long.class, aId)).as("version A = 1").isEqualTo(1L);
        assertThat(jdbc.queryForObject("select version from products where id = ?",
                Long.class, bId)).as("version B = 2").isEqualTo(2L);
    }
}
