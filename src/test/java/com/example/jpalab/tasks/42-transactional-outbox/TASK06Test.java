package com.example.jpalab.tasks.t42;

import com.example.jpalab.entity.OutboxEvent;
import com.example.jpalab.repository.OutboxEventRepository;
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

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 42, задание 06 (6/10): пометка события как обработанного.
 * БД-локальный эффект и пометка PROCESSED — в одной транзакции:
 * строка уходит из PENDING, эффект зафиксирован, processed_at
 * заполнен.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
 */
@SpringBootTest
class TASK06Test {

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    private static final long AGGREGATE_ID = 900003L;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from outbox_events where event_id like 'T42-%'");
        jdbc.update("delete from operation_logs where kind = 'OUTBOX_ORDER_CREATED'");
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

    private Long createPendingEvent(String eventId, long aggregateId) {
        OutboxEvent e = new OutboxEvent(eventId, "ORDER_CREATED", aggregateId,
                "{\"orderId\":" + aggregateId + "}", "PENDING");
        e.setCreatedAt(LocalDateTime.now());
        return tx.execute(s -> outboxEventRepository.save(e).getId());
    }

    @Test
    void markProcessedMovesRowOutOfPending() {
        Long outboxId = createPendingEvent("T42-06-e1", AGGREGATE_ID);
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "markProcessedReport",
                new Class<?>[]{Long.class},
                outboxId);
        assertThat(r).as("markProcessedReport возвращает Map с ключами "
                + "statusBefore / statusAfter / processedAtSet / sideEffectCount / "
                + "pendingCountAfter / journalMatchesEvent")
                .isNotNull();
        assertThat(r.get("statusBefore")).as("до обработки — PENDING").isEqualTo("PENDING");
        assertThat(r.get("statusAfter")).as("после обработки — PROCESSED").isEqualTo("PROCESSED");
        assertThat(r.get("processedAtSet")).as("processed_at заполнен").isEqualTo(true);
        assertThat(((Number) r.get("sideEffectCount")).longValue())
                .as("эффект ровно один").isEqualTo(1L);
        assertThat(((Number) r.get("pendingCountAfter")).longValue())
                .as("из PENDING строка ушла").isEqualTo(0L);
        assertThat(r.get("journalMatchesEvent")).as("журнал ссылается на aggregate_id").isEqualTo(true);

        Integer processed = jdbc.queryForObject(
                "select count(*) from outbox_events where id = ? and status = 'PROCESSED' "
                        + "and processed_at is not null",
                Integer.class, outboxId);
        assertThat(processed).as("в БД строка PROCESSED с processed_at").isEqualTo(1);

        Integer pending = jdbc.queryForObject(
                "select count(*) from outbox_events where id = ? and status = 'PENDING'",
                Integer.class, outboxId);
        assertThat(pending).as("PENDING-строк с этим id — 0").isEqualTo(0);

        Integer logs = jdbc.queryForObject(
                "select count(*) from operation_logs where product_id = ? "
                        + "and kind = 'OUTBOX_ORDER_CREATED'",
                Integer.class, AGGREGATE_ID);
        assertThat(logs).as("в БД строка журнала с product_id = aggregate_id").isEqualTo(1);
    }
}
