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
 * Тема 39, задание 09 (9/10): конфликт при синхронизации коллекции.
 * Попытка обновляет Product (цена) и добавляет в его коллекцию items
 * новый ProductItem; конкурент успевает поднять версию товара — attempt
 * откатывается ВЕГДЕ: и изменение цены, и INSERT строки элемента.
 * Retry заново загружает товар и заново добавляет элемент.
 */
@SpringBootTest
class TASK09Test {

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
    void collectionConflictRollsBackInsertedItems() {
        Long id = createProduct("T39-09-widget", "10.00", 0);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "collectionSyncConflictReport",
                new Class<?>[]{Long.class, String.class, BigDecimal.class},
                id, "T39-09-ITEM", new BigDecimal("99.00"));

        assertThat(report).as("collectionSyncConflictReport должна вернуть Map с ключами "
                + "conflictSeen / itemsAfterFirstAttempt / itemsAfterRetry / "
                + "priceApplied / finalVersion").isNotNull();
        assertThat(report.get("conflictSeen"))
                .as("первая попытка завершилась версионным конфликтом").isEqualTo(true);
        assertThat(asLong(report.get("itemsAfterFirstAttempt")))
                .as("INSERT элемента откатился вместе с attempt — строк 0")
                .isEqualTo(0L);
        assertThat(asLong(report.get("itemsAfterRetry")))
                .as("после retry элемент добавлен — строк 1").isEqualTo(1L);
        assertThat(report.get("priceApplied"))
                .as("цена применена после retry").isEqualTo(true);
        assertThat(asLong(report.get("finalVersion")))
                .as("version: конкурент (v0 -> v1) + retry (v1 -> v2)").isEqualTo(2L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from product_items where product_id = ?",
                Long.class, id)).as("ровно одна строка элемента").isEqualTo(1L);
        assertThat(jdbc.queryForObject(
                "select name from product_items where product_id = ?",
                String.class, id)).as("имя элемента сохранено").isEqualTo("T39-09-ITEM");
        assertThat(jdbc.queryForObject("select price from products where id = ?",
                BigDecimal.class, id)).as("цена = 99.00").isEqualByComparingTo("99.00");
        assertThat(jdbc.queryForObject("select version from products where id = ?",
                Long.class, id)).as("version = 2").isEqualTo(2L);
    }
}
