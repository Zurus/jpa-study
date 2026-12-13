package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioIdempotentOrderService;
import com.example.jpalab.service.ScenarioIdempotentOrderService.OrderLine;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 58 (8/10): идемпотентный upsert заказа.
 *
 * <p>Клиент создаёт заказ с {@code clientOrderId} (idempotency-ключ).
 * Повторный запрос с тем же ключом (таймаут/ретраи) обязан вернуть
 * уже созданный заказ: один заказ в таблице, один набор строк,
 * тот же id. Сейчас каждый вызов создаёт новый заказ — повтор
 * роняет операцию нарушением UNIQUE (client_order_id).</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioIdempotentOrderService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE58Test {

    private static final String CLIENT_ORDER_ID = "T45-58-ORD";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioIdempotentOrderService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from order_items where order_id in "
                + "(select id from orders where client_order_id like 'T45-58-%')");
        jdbc.update("delete from orders where client_order_id like 'T45-58-%'");
        jdbc.update("delete from products where name like 'T45-58-%'");
    }

    @Test
    void repeatedRequestReturnsSameOrder() {
        Long productId = productRepository.save(Product.builder()
                .name("T45-58-P")
                .price(BigDecimal.TEN)
                .stockQuantity(10)
                .build()).getId();

        Long id1 = service.createOrderIfAbsent(CLIENT_ORDER_ID, List.of(
                new OrderLine(productId, 2, new BigDecimal("10.00"))));
        // Повторный запрос (ретраи клиента) с тем же clientOrderId.
        Long id2 = service.createOrderIfAbsent(CLIENT_ORDER_ID, List.of(
                new OrderLine(productId, 2, new BigDecimal("10.00"))));

        assertThat(id2)
                .as("повторный запрос возвращает уже созданный заказ")
                .isEqualTo(id1);

        Integer orders = jdbc.queryForObject(
                "select count(*) from orders where client_order_id = ?",
                Integer.class, CLIENT_ORDER_ID);
        assertThat(orders)
                .as("ровно один заказ с этим clientOrderId (дубля нет)")
                .isEqualTo(1);

        Integer lines = jdbc.queryForObject(
                "select count(*) from order_items where order_id = ?",
                Integer.class, id1);
        assertThat(lines)
                .as("строки заказа не задублированы повторным запросом")
                .isEqualTo(1);

        BigDecimal total = jdbc.queryForObject(
                "select total_amount from orders where id = ?",
                BigDecimal.class, id1);
        assertThat(total)
                .as("totalAmount соответствует строкам (2 × 10.00)")
                .isEqualByComparingTo("20.00");
    }
}
