package com.example.jpalab.tasks.t37;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderItemRepository;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 37, задание 08. Статусная согласованность агрегата: CANCELLED —
 * конечное состояние заказа. cancelOrder переводит заказ в CANCELLED
 * (одиночный UPDATE строки orders); после этого ЛЮБОЕ изменение
 * элементов отклоняется: synchronizeOrderItems бросает
 * IllegalStateException (до commit), в БД изменений нет — элемент A
 * не обновлён, новых элементов нет, статус остаётся CANCELLED.
 *
 * Контракт: методы сервиса
 *   void cancelOrder(Long orderId)
 *   OrderItemsSyncResult synchronizeOrderItems(Long orderId, List&lt;OrderItemDto&gt; incomingItems)
 * — у заказа со статусом CANCELLED синхронизация запрещена.
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения; состояние
 * БД — native-SELECT. До реализации красный: бина 'orderAggregateService' нет.
 */
@SpringBootTest
class TASK08Test {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from order_items");
        jdbc.execute("delete from orders");
        jdbc.execute("delete from products where name like 'T37-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("orderAggregateService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'orderAggregateService'. Создайте @Service "
                    + "com.example.jpalab.service.OrderAggregateService в src/main/java "
                    + "(контракт — README темы 37).", e);
        }
    }

    private Long saveProduct(String name, String price) {
        return productRepository.save(Product.builder()
                .name(name).price(new BigDecimal(price)).stockQuantity(1).build()).getId();
    }

    private Long saveOrder() {
        return orderRepository.save(Order.builder().build()).getId();
    }

    private Long saveOrderItem(Long orderId, Long productId, int qty, String price) {
        return orderItemRepository.save(OrderItem.builder()
                .product(productRepository.findById(productId).orElseThrow())
                .quantity(qty)
                .price(new BigDecimal(price))
                .order(orderRepository.findById(orderId).orElseThrow())
                .build()).getId();
    }

    private List<Long> itemIdsOf(Long orderId) {
        return jdbc.queryForList(
                "select id from order_items where order_id = ? order by id", Long.class, orderId);
    }

    private List<Object[]> itemsOf(Long orderId) {
        return jdbc.query(
                "select product_id, quantity, price from order_items where order_id = ? order by id",
                (rs, rowNum) -> new Object[]{rs.getObject(1), rs.getObject(2), rs.getBigDecimal(3)},
                orderId);
    }

    private String statusOf(Long orderId) {
        return jdbc.queryForObject(
                "select status from orders where id = ?", String.class, orderId);
    }

    @Test
    void cancelledOrderRejectsChanges() {
        Long p1 = saveProduct("T37-08-P1", "10.00");
        Long p2 = saveProduct("T37-08-P2", "5.00");
        Long orderId = saveOrder();
        Long a = saveOrderItem(orderId, p1, 1, "10.00");

        TaskTestSupport.invoke(requireService(),
                "cancelOrder", new Class<?>[]{Long.class}, orderId);
        assertThat(statusOf(orderId)).as("cancelOrder переводит заказ в CANCELLED")
                .isEqualTo("CANCELLED");

        assertThatThrownBy(() -> TaskTestSupport.invoke(requireService(),
                "synchronizeOrderItems", new Class<?>[]{Long.class, List.class},
                orderId, List.of(
                        new OrderItemDto(a, p1, 2, new BigDecimal("10.00")),
                        new OrderItemDto(null, p2, 1, new BigDecimal("5.00")))))
                .as("изменение элементов CANCELLED-заказа запрещено")
                .isInstanceOf(IllegalStateException.class);

        assertThat(itemIdsOf(orderId)).as("откат: элементы не тронуты").containsExactly(a);
        List<Object[]> rows = itemsOf(orderId);
        assertThat(rows).hasSize(1);
        assertThat(((Number) rows.get(0)[1]).intValue()).isEqualTo(1);
        assertThat(statusOf(orderId)).isEqualTo("CANCELLED");
    }
}
