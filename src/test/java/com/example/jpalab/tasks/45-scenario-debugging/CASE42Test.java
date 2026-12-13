package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioOutboxProductRepository;
import com.example.jpalab.service.ScenarioOutboxService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 42 (2/10): transactional outbox без транзакции.
 *
 * <p>Сценарий: операция «создать заказ + записать событие
 * ORDER_CREATED в outbox-журнал» (тема 42). Если после
 * публикации события проверка остатка не проходит, внешняя
 * транзакция откатывается — и событие ОБЯЗАНО откатиться
 * вместе с ней. Сейчас запись события уходит в отдельную
 * вложенную транзакцию и коммитится сразу: в журнале остаётся
 * «сиротское» событие без своего заказа.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/service/
 * ScenarioOutboxEventWriter.java} и/или {@code
 * ScenarioOutboxService.java}) и исправь его. Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE42Test {

    private static final String NAME = "T45-42-ITEM";
    private static final String EVENT_ID = "T45-42-EV-1";

    @Autowired
    private ScenarioOutboxProductRepository productRepository;

    @Autowired
    private ScenarioOutboxService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from orders where product_id in (select id from products where name = ?)", NAME);
        jdbc.update("delete from products where name = ?", NAME);
        jdbc.update("delete from outbox_events where event_id = ?", EVENT_ID);
    }

    @Test
    void eventDoesNotSurviveRolledBackOrder() {
        // Товар без остатка: операция обязательно откатится.
        productRepository.save(Product.builder()
                .name(NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(0)
                .build());

        assertThatThrownBy(() -> service.createOrderAndPublish(NAME, 1, EVENT_ID))
                .as("операция отклоняется: остатка нет")
                .isInstanceOf(IllegalStateException.class);

        Integer orders = jdbc.queryForObject(
                "select count(*) from orders where product_id in (select id from products where name = ?)",
                Integer.class, NAME);
        assertThat(orders)
                .as("откатившаяся операция не оставляет заказа")
                .isEqualTo(0);

        Integer events = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id = ?", Integer.class, EVENT_ID);
        assertThat(events)
                .as("сиротского события быть не может: событие откатилось вместе с заказом")
                .isEqualTo(0);
    }
}
