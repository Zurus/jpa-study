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
 * Тема 42, задание 07 (7/10): обработка нескольких событий.
 * Producer создаёт партию (5 заказов + 5 событий, каждый — в своей
 * tx), consumer доводит очередь до пустоты: каждое событие
 * доставлено ровно один раз.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
 */
@SpringBootTest
class TASK07Test {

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
        p.setStockQuantity(1000);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    @Test
    void batchProcessingCoversAllEvents() {
        Long productId = createProduct("T42-07-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "processMultipleReport",
                new Class<?>[]{String.class, Long.class, int.class},
                "T42-07", productId, 5);
        assertThat(r).as("processMultipleReport возвращает Map с ключами "
                + "eventsCreated / processed / pendingLeft / sideEffectCount / duplicates")
                .isNotNull();
        assertThat(((Number) r.get("eventsCreated")).longValue()).as("создано 5 событий").isEqualTo(5L);
        assertThat(((Number) r.get("processed")).longValue()).as("обработано 5").isEqualTo(5L);
        assertThat(((Number) r.get("pendingLeft")).longValue()).as("очередь пуста").isEqualTo(0L);
        assertThat(((Number) r.get("sideEffectCount")).longValue()).as("эффектов ровно 5").isEqualTo(5L);
        assertThat(((Number) r.get("duplicates")).longValue()).as("дублей нет").isEqualTo(0L);

        Integer orders = jdbc.queryForObject(
                "select count(*) from orders where client_order_id like 'T42-07-%'",
                Integer.class);
        assertThat(orders).as("в БД 5 заказов").isEqualTo(5);

        Integer processed = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id like 'T42-07-%' and status = 'PROCESSED'",
                Integer.class);
        assertThat(processed).as("в БД 5 строк PROCESSED").isEqualTo(5);

        Integer pending = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id like 'T42-07-%' and status = 'PENDING'",
                Integer.class);
        assertThat(pending).as("PENDING не осталось").isEqualTo(0);

        Integer logs = jdbc.queryForObject(
                "select count(*) from operation_logs where kind = 'OUTBOX_ORDER_CREATED'",
                Integer.class);
        assertThat(logs).as("в БД 5 строк журнала — по одной на событие").isEqualTo(5);
    }
}
