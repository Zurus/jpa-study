package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.OutboxEvent;
import com.example.jpalab.repository.OutboxEventRepository;
import com.example.jpalab.service.ScenarioOutboxDeliveryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 59 (9/10): transactional outbox и повторная
 * доставка.
 *
 * <p>Доставка outbox-событий — at-least-once: запись может быть
 * доставлена ДВАЖДЫ (подтверждение потеряно, поллингер
 * перезапустили). Побочный эффект доставки (строка журнала
 * {@code operation_logs}) обязан применяться ровно ОДИН раз:
 * повторная доставка уже доставленного события — no-op
 * (вернуть false), а «свежее» событие доставляется как обычно.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioOutboxDeliveryService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE59Test {

    private static final String EVENT_1 = "T45-59-E1";
    private static final String EVENT_2 = "T45-59-E2";
    private static final long AGGREGATE_1 = 591L;
    private static final long AGGREGATE_2 = 592L;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ScenarioOutboxDeliveryService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from operation_logs where product_id in (591, 592)");
        jdbc.update("delete from outbox_events where event_id like 'T45-59%'");
    }

    private int journalRows(long aggregateId) {
        return jdbc.queryForObject(
                "select count(*) from operation_logs where product_id = ?",
                Integer.class, aggregateId);
    }

    @Test
    void redeliveryDoesNotDoubleApplyEffect() {
        outboxEventRepository.save(new OutboxEvent(
                EVENT_1, "ORDER_CREATED", AGGREGATE_1, "payload", "PENDING"));
        outboxEventRepository.save(new OutboxEvent(
                EVENT_2, "ORDER_CONFIRMED", AGGREGATE_2, "payload", "PENDING"));

        boolean first = service.deliver(EVENT_1);
        // Повторная доставка того же события (at-least-once).
        boolean second = service.deliver(EVENT_1);
        // Другое, ещё не доставленное событие.
        boolean other = service.deliver(EVENT_2);

        assertThat(first)
                .as("первая доставка: событие применено")
                .isTrue();
        assertThat(second)
                .as("повторная доставка уже доставленного события — "
                        + "no-op (false)")
                .isFalse();
        assertThat(other)
                .as("свежее событие доставляется как обычно")
                .isTrue();

        assertThat(journalRows(AGGREGATE_1))
                .as("побочный эффект первого события применён ровно "
                        + "один раз (дубля строки журнала нет)")
                .isEqualTo(1);
        assertThat(journalRows(AGGREGATE_2))
                .isEqualTo(1);

        String status1 = jdbc.queryForObject(
                "select status from outbox_events where event_id = ?",
                String.class, EVENT_1);
        assertThat(status1)
                .as("запись помечена PROCESSED")
                .isEqualTo("PROCESSED");

        Boolean processedAt = jdbc.queryForObject(
                "select processed_at is not null from outbox_events "
                        + "where event_id = ?",
                Boolean.class, EVENT_1);
        assertThat(processedAt)
                .as("штамп processed_at проставлен")
                .isTrue();
    }
}
