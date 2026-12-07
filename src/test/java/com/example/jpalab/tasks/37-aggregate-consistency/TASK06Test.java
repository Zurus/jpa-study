package com.example.jpalab.tasks.t37;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.dto.OrderItemsSyncResult;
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

/**
 * Тема 37, задание 06. Пересчёт totalAmount: согласованность агрегата
 * включает его производную величину — после каждой синхронизации
 * Order.totalAmount обязан равняться сумме quantity * price по
 * ОСТАВШИМСЯ элементам (в том числе когда элементы удалены). Здесь:
 * заказ с A (2×10.00) и B (1×5.00), синхронизация оставляет только A
 * с количеством 3 — итог 30.00 (до синхронизации total_amount в
 * фикстуре null).
 *
 * Контракт: тот же метод
 *   OrderItemsSyncResult synchronizeOrderItems(Long orderId, List&lt;OrderItemDto&gt; incomingItems)
 * — после применения изменений к коллекции пересчитывает totalAmount
 * управляемого Order (запись поля — dirty UPDATE строки orders).
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения; состояние
 * БД — native-SELECT. До реализации красный: бина 'orderAggregateService' нет.
 */
@SpringBootTest
class TASK06Test {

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

    private BigDecimal totalOf(Long orderId) {
        return jdbc.queryForObject(
                "select total_amount from orders where id = ?", BigDecimal.class, orderId);
    }

    @Test
    void recalculatesTotalAmount() {
        Long p1 = saveProduct("T37-06-P1", "10.00");
        Long p2 = saveProduct("T37-06-P2", "5.00");
        Long orderId = saveOrder();
        Long a = saveOrderItem(orderId, p1, 2, "10.00");
        saveOrderItem(orderId, p2, 1, "5.00");

        OrderItemsSyncResult r = TaskTestSupport.invoke(requireService(),
                "synchronizeOrderItems", new Class<?>[]{Long.class, List.class},
                orderId, List.of(
                        new OrderItemDto(a, p1, 3, new BigDecimal("10.00"))));

        assertThat(r.created()).isZero();
        assertThat(r.updated()).isEqualTo(1);
        assertThat(r.deleted()).as("элемент B отсутствует во входной коллекции").isEqualTo(1);
        assertThat(r.ignored()).isZero();

        assertThat(itemIdsOf(orderId)).containsExactly(a);
        assertThat(totalOf(orderId))
                .as("totalAmount пересчитан по оставшимся элементам: 3 × 10.00")
                .isEqualByComparingTo("30.00");
    }
}
