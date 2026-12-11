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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 44, задание 09 (9/10): bulk update и Auditing: аудиторский
 * след слеп к bulk.
 *
 * @LastModifiedDate двигает Hibernate только в SQL, который он
 * генерирует сам; bulk-SQL мимо слушателей: N строк изменились, и ни
 * одна не получила аудиторской пометки. Построчное обновление ту же
 * «аудит» — контраст фиксируется на одной партии.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK09Test {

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


    @Test
    void bulkUpdateBypassesAuditingListeners() {
        List<Long> ids = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            ids.add(createProduct("T44-09-P" + i, "100.00", 1, ProductStatus.ACTIVE));
        }
        Map<Long, LocalDateTime> before = new HashMap<>();
        for (Long id : ids) {
            before.put(id, jdbc.queryForObject(
                    "select updated_at from products where id = ?", LocalDateTime.class, id));
        }
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.<Map<String, Object>>invoke(svc, "auditingAfterBulk",
                new Class<?>[]{String.class}, "T44-09-%");

        assertThat(((Number) r.get("bulkAffected")).intValue()).isEqualTo(4);
        assertThat(((Number) r.get("rowsWithChangedUpdatedAtAfterBulk")).intValue())
                .as("bulk изменил данные, но не аудиторскую колонку — дельта 0")
                .isZero();
        assertThat(((Number) r.get("perRowUpdated")).intValue()).isEqualTo(1);
        assertThat(((Number) r.get("rowsWithChangedUpdatedAtAfterPerRow")).intValue())
                .as("построчное обновление аудиторскую колонку двигает").isEqualTo(1);
        assertThat(r.get("auditBlindToBulk")).as("bulk слеп к Auditing").isEqualTo(true);

        Long perRowId = ids.get(0);
        for (Long id : ids) {
            LocalDateTime after = jdbc.queryForObject(
                    "select updated_at from products where id = ?", LocalDateTime.class, id);
            if (id.equals(perRowId)) {
                assertThat(after)
                        .as("у построчной строки (первая по id) updated_at изменилось")
                        .isNotEqualTo(before.get(id));
            } else {
                assertThat(after)
                        .as("у остальных строк партии updated_at не изменилось")
                        .isEqualTo(before.get(id));
            }
        }
    }
}
