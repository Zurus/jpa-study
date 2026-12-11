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
 * Тема 42, задание 10 (10/10): ловушка — событие сохранено, но
 * бизнес-операция не выполнена. Событие в СВОЙ tx (коммит),
 * заказ в другую tx (откат) — в outbox остаётся сиротское событие
 * о несуществующем заказе.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'outboxService'.
 */
@SpringBootTest
class TASK10Test {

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
    void orphanEventWhenBusinessFailsAfterEventCommit() {
        Long productId = createProduct("T42-10-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "orphanEventTrapReport",
                new Class<?>[]{String.class, Long.class, int.class, String.class},
                "T42-10-order", productId, 1, "10.00");
        assertThat(r).as("orphanEventTrapReport возвращает Map с ключами "
                + "eventExists / orderExists / orphanEvent")
                .isNotNull();
        assertThat(r.get("eventExists")).as("событие закоммичено и осталось").isEqualTo(true);
        assertThat(r.get("orderExists")).as("заказа в БД нет").isEqualTo(false);
        assertThat(r.get("orphanEvent")).as("сиротское событие: факт откатился, событие нет").isEqualTo(true);

        Integer events = jdbc.queryForObject(
                "select count(*) from outbox_events where event_id = ? and status = 'PENDING'",
                Integer.class, "T42-10-order");
        assertThat(events).as("в БД строка outbox осталась (PENDING)").isEqualTo(1);

        Integer orders = jdbc.queryForObject(
                "select count(*) from orders where client_order_id = ?",
                Integer.class, "T42-10-order");
        assertThat(orders).as("в БД заказа нет — откат бизнес-операции").isEqualTo(0);
    }
}
