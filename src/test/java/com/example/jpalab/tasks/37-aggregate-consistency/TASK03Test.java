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

/**
 * Тема 37, задание 03. Обновление существующего элемента: DTO с id
 * собственного элемента заказа (item.order.id == orderId) обновляет
 * количество и цену СУЩЕСТВУЮЩЕЙ строки — dirty checking выставляет
 * UPDATE, id строки сохраняется, новых строк нет. productId из
 * обновляющего DTO в этой теме не применяется (элемент остаётся на
 * своём товаре — см. контракт README темы 37).
 *
 * Контракт: метод сервиса
 *   void updateOrderItem(Long orderId, OrderItemDto updated)
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения; состояние
 * БД — native-SELECT. До реализации красный: бина 'orderAggregateService' нет.
 */
@SpringBootTest
class TASK03Test {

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

    private void expectItem(Object[] row, Long productId, int qty, String price) {
        assertThat(row[0]).as("product_id").isEqualTo(productId);
        assertThat(((Number) row[1]).intValue()).as("quantity").isEqualTo(qty);
        assertThat((BigDecimal) row[2]).as("price").isEqualByComparingTo(price);
    }

    @Test
    void updatesExistingItem() {
        Long p1 = saveProduct("T37-03-P1", "10.00");
        Long orderId = saveOrder();
        Long a = saveOrderItem(orderId, p1, 1, "10.00");

        TaskTestSupport.invoke(requireService(),
                "updateOrderItem", new Class<?>[]{Long.class, OrderItemDto.class},
                orderId, new OrderItemDto(a, p1, 5, new BigDecimal("7.50")));

        assertThat(itemIdsOf(orderId))
                .as("новый элемент не создан — ровно одна строка, id тот же")
                .containsExactly(a);
        List<Object[]> rows = itemsOf(orderId);
        assertThat(rows).hasSize(1);
        expectItem(rows.get(0), p1, 5, "7.50");
    }
}
