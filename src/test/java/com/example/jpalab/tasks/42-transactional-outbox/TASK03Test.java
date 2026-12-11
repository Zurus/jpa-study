package com.example.jpalab.tasks.t42;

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
 * Тема 42, задание 03 (3/10): отсутствие outbox-записи при rollback.
 * Падающий шаг до коммита откатывает ОБА факта — ни заказа, ни
 * события в БД нет.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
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
        jdbc.update("delete from outbox_events where event_id like 'T42-%'");
        jdbc.update("delete from operation_logs where kind = 'OUTBOX_ORDER_CREATED'");
        jdbc.update("delete from order_items where order_id in "
                + "(select id from orders where client_order_id like 'T42-%')");
        jdbc.update("delete from orders where client_order_id like 'T42-%'");
        jdbc.update("delete from products where name like 'T42-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("outboxService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'outboxService'. Создайте @Service com.example.jpalab.service.OutboxService "
                    + "в src/main/java (стартовый код — в README и TASK-01 темы 42).", e);
        }
    }

    private Long createProduct(String name) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(BigDecimal.TEN);
        p.setStockQuantity(100);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    @Test
    void rollbackLeavesNoOutboxRow() {
        Long productId = createProduct("T42-03-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "rollbackNoOutboxReport",
                new Class<?>[]{String.class, Long.class, int.class, String.class},
                "T42-03-order", productId, 1, "10.00");
        assertThat(r).as("rollbackNoOutboxReport возвращает Map с ключами "
                + "rollbackHappened / orderExists / outboxRowCount")
                .isNotNull();
        assertThat(r.get("rollbackHappened")).as("откат случился").isEqualTo(true);
        assertThat(r.get("orderExists")).as("заказ в БД отсутствует").isEqualTo(false);
        assertThat(((Number) r.get("outboxRowCount")).longValue())
                .as("строк outbox нет").isEqualTo(0L);

        Integer orders = jdbc.queryForObject(
                "select count(*) from orders where client_order_id = ?",
                Integer.class, "T42-03-order");
        assertThat(orders).as("в БД заказа нет").isEqualTo(0);

        Integer events = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id = ?",
                Integer.class, "T42-03-order");
        assertThat(events).as("в БД строки outbox нет").isEqualTo(0);
    }
}
