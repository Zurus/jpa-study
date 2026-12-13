package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioOrderItemsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 24 (4/10): ленивая коллекция вне транзакции.
 *
 * Сценарий: {@code ScenarioOrderItemsService.orderItemQuantities}
 * возвращает количества товаров в элементах заказа. Коллекция
 * {@code Order.items} ленивая (LAZY) и читается только в рамках открытой
 * сессии/транзакции.
 *
 * Сейчас заказ загружается отдельным (мгновенно завершающимся) вызовом
 * репозитория, а коллекция элементов вычитывается ПОСЛЕ его завершения —
 * вне сессии: LazyInitializationException.
 *
 * До исправления тест красный. Исправь
 * (src/main/java/com/example/jpalab/service/ScenarioOrderItemsService.java)
 * так, чтобы коллекция читалась внутри открытой транзакции.
 * Тест менять нельзя.
 */
@SpringBootTest
class CASE24Test {

    private static final String CLIENT_ORDER_ID = "T45-24-ORDER";
    private static final String PRODUCT_NAME = "T45-24-PROD";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ScenarioOrderItemsService orderItemsService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from order_items where order_id in "
                + "(select id from orders where client_order_id = 'T45-24-ORDER')");
        jdbc.update("delete from orders where client_order_id = 'T45-24-ORDER'");
        jdbc.update("delete from products where name = 'T45-24-PROD'");
    }

    private Long seedOrder() {
        Product product = productRepository.save(Product.builder()
                .name(PRODUCT_NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(100)
                .build());

        Order order = Order.builder()
                .product(product)
                .clientOrderId(CLIENT_ORDER_ID)
                .build();
        OrderItem item1 = OrderItem.builder()
                .product(product).quantity(2).price(new BigDecimal("10.00")).order(order).build();
        OrderItem item2 = OrderItem.builder()
                .product(product).quantity(3).price(new BigDecimal("10.00")).order(order).build();
        order.getItems().add(item1);
        order.getItems().add(item2);
        return orderRepository.save(order).getId();
    }

    @Test
    void orderItemsAreReadable() {
        Long orderId = seedOrder();

        List<Integer> quantities = orderItemsService.orderItemQuantities(orderId);

        assertThat(quantities)
                .as("количества элементов заказа читаются без ошибки")
                .containsExactly(2, 3);
    }
}
