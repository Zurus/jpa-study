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
 * Тема 42, задание 09 (9/10): порядок обработки событий.
 * Consumer выбирает PENDING-строки в порядке возрастания id
 * (FIFO = порядок создания) и обрабатывает по одной; порядок
 * подтверждён отчётом и порядком строк журнала.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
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

    private static final int COUNT = 5;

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

    @SuppressWarnings("unchecked")
    @Test
    void eventsProcessedInCreationOrder() {
        Long productId = createProduct("T42-09-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "orderedProcessingReport",
                new Class<?>[]{String.class, Long.class, int.class},
                "T42-09", productId, COUNT);
        assertThat(r).as("orderedProcessingReport возвращает Map с ключами "
                + "processedOrder / fifoOrder / allProcessed / sideEffectCount / journalOrderMatches")
                .isNotNull();

        List<Long> dbOrder = jdbc.queryForList(
                "select id from outbox_events where event_id like 'T42-09-%' order by id",
                Long.class);
        assertThat(dbOrder).as("в БД 5 строк outbox").hasSize(COUNT);

        List<Long> processedOrder = (List<Long>) r.get("processedOrder");
        assertThat(processedOrder).as("processedOrder — id в порядке обработки")
                .containsExactlyElementsOf(dbOrder);
        assertThat(r.get("fifoOrder")).as("FIFO: возрастание id = порядок создания").isEqualTo(true);
        assertThat(r.get("allProcessed")).as("все строки PROCESSED").isEqualTo(true);
        assertThat(((Number) r.get("sideEffectCount")).longValue()).as("эффектов ровно 5").isEqualTo(5L);
        assertThat(r.get("journalOrderMatches")).as("журнал подтверждает FIFO-порядок").isEqualTo(true);

        Integer processed = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id like 'T42-09-%' and status = 'PROCESSED'",
                Integer.class);
        assertThat(processed).as("в БД 5 строк PROCESSED").isEqualTo(5);

        // Независимое подтверждение: строки журнала по порядку их id
        // ссылаются на заказы в FIFO-порядке событий.
        List<Long> journalOrder = jdbc.queryForList(
                "select ol.product_id from operation_logs ol "
                        + "join outbox_events oe on oe.aggregate_id = ol.product_id "
                        + "where ol.kind = 'OUTBOX_ORDER_CREATED' "
                        + "and oe.event_id like 'T42-09-%' order by ol.id",
                Long.class);
        assertThat(journalOrder).hasSize(5);
        List<Long> expectedAggregates = jdbc.queryForList(
                "select aggregate_id from outbox_events where event_id like 'T42-09-%' order by id",
                Long.class);
        assertThat(journalOrder)
                .as("журнал (по своим id) записан в том же FIFO-порядке")
                .containsExactlyElementsOf(expectedAggregates);
    }
}
