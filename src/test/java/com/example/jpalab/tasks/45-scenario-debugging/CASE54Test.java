package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.entity.OrderStatus;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioCancelledOrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 54 (4/10): целостность агрегата и CANCELLED заказ.
 *
 * <p>Предметная область: заказ — неизменяемый после отмены.
 * Попытка добавить элемент в CANCELLED-заказ (и пересчитать его
 * totalAmount) должна быть отклонена (IllegalStateException);
 * строка заказа и её элементы в БД не должны меняться:
 * «отменён = заморожен».</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioCancelledOrderService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE54Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ScenarioCancelledOrderService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from order_items where order_id in "
                + "(select id from orders where client_order_id like 'T45-54-%')");
        jdbc.update("delete from orders where client_order_id like 'T45-54-%'");
        jdbc.update("delete from products where name like 'T45-54-%'");
    }

    @Test
    void cancelledOrderIsImmutable() {
        Product product = productRepository.save(Product.builder()
                .name("T45-54-P")
                .price(BigDecimal.TEN)
                .stockQuantity(5)
                .build());

        Order order = Order.builder()
                .clientOrderId("T45-54-ORD")
                .status(OrderStatus.CANCELLED)
                .totalAmount(new BigDecimal("20.00"))
                .build();
        OrderItem item = OrderItem.builder()
                .product(product)
                .quantity(2)
                .price(new BigDecimal("10.00"))
                .build();
        item.setOrder(order);
        order.getItems().add(item);
        order = orderRepository.save(order);
        final Long orderId = order.getId();

        assertThatThrownBy(() -> service.addOrderItem(
                orderId, product.getId(), 1, new BigDecimal("5.00")))
                .as("изменение CANCELLED-заказа отклонено")
                .isInstanceOf(IllegalStateException.class);

        Integer lines = jdbc.queryForObject(
                "select count(*) from order_items where order_id = ?",
                Integer.class, orderId);
        assertThat(lines)
                .as("в CANCELLED-заказ не добавился элемент")
                .isEqualTo(1);

        BigDecimal total = jdbc.queryForObject(
                "select total_amount from orders where id = ?",
                BigDecimal.class, orderId);
        assertThat(total)
                .as("totalAmount CANCELLED-заказа не пересчитан")
                .isEqualByComparingTo("20.00");

        String status = jdbc.queryForObject(
                "select status from orders where id = ?",
                String.class, orderId);
        assertThat(status)
                .isEqualTo("CANCELLED");
    }
}
