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
 * Тема 42, задание 04 (4/10): повторная обработка outbox-записи.
 * Первый вызов доставляет событие (журнал + PROCESSED в одной tx),
 * второй — пропускает: дубля эффекта нет (строка журнала ровно 1).
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
 */
@SpringBootTest
class TASK04Test {

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    private static final long AGGREGATE_ID = 900001L;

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
    void reprocessAlreadyProcessedRowIsSkipped() {
        Long outboxId = createPendingEvent("T42-04-e1", AGGREGATE_ID);
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "reprocessOutboxReport",
                new Class<?>[]{Long.class},
                outboxId);
        assertThat(r).as("reprocessOutboxReport возвращает Map с ключами "
                + "processingInvocations / skippedInvocations / sideEffectCount / duplicates / rowStatus")
                .isNotNull();
        assertThat(((Number) r.get("processingInvocations")).longValue())
                .as("два вызова обработки").isEqualTo(2L);
        assertThat(((Number) r.get("skippedInvocations")).longValue())
                .as("повторный вызов пропустил запись").isEqualTo(1L);
        assertThat(((Number) r.get("sideEffectCount")).longValue())
                .as("эффект ровно один").isEqualTo(1L);
        assertThat(((Number) r.get("duplicates")).longValue())
                .as("дублей эффекта нет").isEqualTo(0L);
        assertThat(r.get("rowStatus")).as("строка PROCESSED").isEqualTo("PROCESSED");

        Integer processed = jdbc.queryForObject(
                "select count(*) from outbox_events where id = ? and status = 'PROCESSED' "
                        + "and processed_at is not null",
                Integer.class, outboxId);
        assertThat(processed).as("в БД строка PROCESSED с processed_at").isEqualTo(1);

        Integer logs = jdbc.queryForObject(
                "select count(*) from operation_logs where product_id = ? "
                        + "and kind = 'OUTBOX_ORDER_CREATED'",
                Integer.class, AGGREGATE_ID);
        assertThat(logs).as("в БД строка журнала ровно одна — дубля нет").isEqualTo(1);
    }
}
