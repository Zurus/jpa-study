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
 * Тема 42, задание 02 (2/10): outbox-запись после успешного создания
 * Order. Закоммиченная строка outbox корректно ссылается на
 * бизнес-факт (тип, aggregate_id, payload с id заказа, createdAt,
 * PENDING) — готова к доставке.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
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
        p.setPrice(new BigDecimal("5.50"));
        p.setStockQuantity(100);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    @Test
    void outboxRecordHasCorrectReferences() {
        Long productId = createProduct("T42-02-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "outboxRecordReport",
                new Class<?>[]{String.class, Long.class, int.class, String.class},
                "T42-02-order", productId, 2, "5.50");
        assertThat(r).as("outboxRecordReport возвращает Map с ключами "
                + "recordId / committedRowVisible / typeMatches / aggregateIdMatches / "
                + "payloadHasOrderId / createdAtSet / statusIsPending")
                .isNotNull();
        assertThat(r.get("recordId")).as("id строки outbox").isNotNull();
        assertThat(r.get("committedRowVisible")).as("строка видна после коммита").isEqualTo(true);
        assertThat(r.get("typeMatches")).as("type = ORDER_CREATED").isEqualTo(true);
        assertThat(r.get("aggregateIdMatches")).as("aggregate_id = id заказа").isEqualTo(true);
        assertThat(r.get("payloadHasOrderId")).as("payload содержит id заказа").isEqualTo(true);
        assertThat(r.get("createdAtSet")).as("createdAt заполнен").isEqualTo(true);
        assertThat(r.get("statusIsPending")).as("статус PENDING").isEqualTo(true);

        Long orderId = jdbc.queryForObject(
                "select id from orders where client_order_id = ?", Long.class, "T42-02-order");
        Integer fields = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id = ? "
                        + "and type = 'ORDER_CREATED' and aggregate_id = ? "
                        + "and created_at is not null and status = 'PENDING'",
                Integer.class, "T42-02-order", orderId);
        assertThat(fields).as("в БД строка со всеми требуемыми полями").isEqualTo(1);

        String payload = jdbc.queryForObject(
                "select payload from outbox_events where event_id = ?",
                String.class, "T42-02-order");
        assertThat(payload).as("payload содержит id заказа").contains(String.valueOf(orderId));
    }
}
