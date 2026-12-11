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
 * Тема 42, задание 01 (1/10): создание Order и события в одной
 * транзакции. После операции в БД ровно один заказ и ровно одна
 * outbox-строка (PENDING, aggregate_id = id заказа) — пара
 * закоммичена нераздельно.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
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
    void orderAndEventCommitTogether() {
        Long productId = createProduct("T42-01-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "createOrderWithOutboxReport",
                new Class<?>[]{String.class, Long.class, int.class, String.class},
                "T42-01-order", productId, 3, "10.00");
        assertThat(r).as("createOrderWithOutboxReport возвращает Map с ключами "
                + "orderExists / outboxRowCount / bothCommitted / statusPending")
                .isNotNull();
        assertThat(r.get("orderExists")).as("заказ закоммичен").isEqualTo(true);
        assertThat(((Number) r.get("outboxRowCount")).longValue())
                .as("ровно одна строка outbox").isEqualTo(1L);
        assertThat(r.get("bothCommitted")).as("после коммита видны оба факта").isEqualTo(true);
        assertThat(r.get("statusPending")).as("событие PENDING").isEqualTo(true);

        Integer orders = jdbc.queryForObject(
                "select count(*) from orders where client_order_id = ?",
                Integer.class, "T42-01-order");
        assertThat(orders).as("в БД ровно один заказ").isEqualTo(1);

        Integer events = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id = ?",
                Integer.class, "T42-01-order");
        assertThat(events).as("в БД ровно одна строка outbox").isEqualTo(1);

        Integer pending = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id = ? and status = 'PENDING'",
                Integer.class, "T42-01-order");
        assertThat(pending).as("событие в статусе PENDING").isEqualTo(1);

        Long orderId = jdbc.queryForObject(
                "select id from orders where client_order_id = ?", Long.class, "T42-01-order");
        Long aggregateId = jdbc.queryForObject(
                "select aggregate_id from outbox_events where event_id = ?",
                Long.class, "T42-01-order");
        assertThat(aggregateId).as("aggregate_id = id заказа").isEqualTo(orderId);
    }
}
