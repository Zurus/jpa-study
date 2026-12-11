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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 42, задание 08 (8/10): ошибка обработки одного события.
 * Сбой на позиции failAt откатывает только то событие: строка
 * остаётся PENDING (без эффекта), остальные обработаны, обработчик
 * не упал.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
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

    private static final int COUNT = 4;
    private static final int FAIL_AT = 1;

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
    void oneFailingEventDoesNotSinkBatch() {
        Long productId = createProduct("T42-08-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "failingEventHandlerReport",
                new Class<?>[]{String.class, Long.class, int.class, int.class},
                "T42-08", productId, COUNT, FAIL_AT);
        assertThat(r).as("failingEventHandlerReport возвращает Map с ключами "
                + "totalCreated / processedCount / failedCount / failedStillPending / "
                + "failedHasSideEffect / othersProcessed / processorSurvived")
                .isNotNull();
        assertThat(((Number) r.get("totalCreated")).longValue()).as("создано 4 события").isEqualTo(4L);
        assertThat(((Number) r.get("processedCount")).longValue()).as("обработано 3").isEqualTo(3L);
        assertThat(((Number) r.get("failedCount")).longValue()).as("упало 1").isEqualTo(1L);
        assertThat(r.get("failedStillPending")).as("упавшая строка осталась PENDING").isEqualTo(true);
        assertThat(r.get("failedHasSideEffect")).as("у упавшей строки нет эффекта").isEqualTo(false);
        assertThat(r.get("othersProcessed")).as("остальные обработаны").isEqualTo(true);
        assertThat(r.get("processorSurvived")).as("обработчик не упал").isEqualTo(true);

        List<Long> eventIds = jdbc.queryForList(
                "select id from outbox_events where event_id like 'T42-08-%' order by id",
                Long.class);
        assertThat(eventIds).as("в БД 4 строки outbox").hasSize(4);

        Long failedId = eventIds.get(FAIL_AT);
        Integer failedPending = jdbc.queryForObject(
                "select count(*) from outbox_events where id = ? and status = 'PENDING'",
                Integer.class, failedId);
        assertThat(failedPending).as("строка на позиции failAt осталась PENDING").isEqualTo(1);

        Integer failedLogs = jdbc.queryForObject(
                "select count(*) from operation_logs ol where ol.kind = 'OUTBOX_ORDER_CREATED' "
                        + "and ol.product_id = (select aggregate_id from outbox_events where id = ?)",
                Integer.class, failedId);
        assertThat(failedLogs).as("у упавшей строки эффекта нет (откат унёс и его)").isEqualTo(0);

        Integer othersProcessed = jdbc.queryForObject(
                "select count(*) from outbox_events where id <> ? and event_id like 'T42-08-%' "
                        + "and status = 'PROCESSED'",
                Integer.class, failedId);
        assertThat(othersProcessed).as("остальные 3 строки PROCESSED").isEqualTo(3);

        Integer logs = jdbc.queryForObject(
                "select count(*) from operation_logs where kind = 'OUTBOX_ORDER_CREATED'",
                Integer.class);
        assertThat(logs).as("эффектов ровно 3 — по одному на обработанное событие").isEqualTo(3);
    }
}
