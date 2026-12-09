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
 * Тема 39, задание 02 (2/10): тип исключения при версионном конфликте
 * на двух границах. Через Spring Data репозиторий ({@code save}) летит
 * {@code ObjectOptimisticLockingFailureException} — подтип
 * {@code org.springframework.dao.OptimisticLockingFailureException} (его
 * и ловят в приложении); через прямой {@code em.merge} — JPA
 * {@code OptimisticLockException}. В обоих случаях причина —
 * {@code StaleObjectStateException}, и UPDATE проигравших не выполняется —
 * цену поднимают только «победители».
 */
@SpringBootTest
class TASK02Test {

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
    void exceptionTypesOnBothBoundaries() {
        Long id = createProduct("T39-02-widget", "10.00", 0);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "exceptionReport",
                new Class<?>[]{Long.class},
                id);

        assertThat(report).as("exceptionReport должна вернуть Map с ключами "
                + "repoExceptionName / mergeExceptionName / mergeCauseName / "
                + "finalPrice / finalVersion").isNotNull();
        assertThat(report.get("repoExceptionName"))
                .as("через productRepository.save(stale) летит "
                        + "ObjectOptimisticLockingFailureException — подтип "
                        + "org.springframework.dao.OptimisticLockingFailureException")
                .isEqualTo("ObjectOptimisticLockingFailureException");
        assertThat(report.get("mergeExceptionName"))
                .as("через em.merge(stale) летит JPA OptimisticLockException")
                .isEqualTo("OptimisticLockException");
        assertThat(report.get("mergeCauseName"))
                .as("причина JPA-исключения — org.hibernate.StaleObjectStateException; "
                        + "та же причина и у исключения репозиторийной границы")
                .isEqualTo("StaleObjectStateException");
        assertThat((BigDecimal) report.get("finalPrice"))
                .as("цену подняли только два «победителя»: 10.00 + 1.00 + 1.00")
                .isEqualByComparingTo("12.00");
        assertThat(asLong(report.get("finalVersion")))
                .as("version поднялась ровно на 2 (по одному за победителя)").isEqualTo(2L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select price from products where id = ?",
                BigDecimal.class, id)).as("price = 12.00").isEqualByComparingTo("12.00");
        assertThat(jdbc.queryForObject("select version from products where id = ?",
                Long.class, id)).as("version = 2").isEqualTo(2L);
    }
}
