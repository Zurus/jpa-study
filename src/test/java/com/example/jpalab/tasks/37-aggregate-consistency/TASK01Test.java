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
 * Тема 37, задание 01. Вход в тему: агрегат Order + OrderItem — первый
 * случай. В одной транзакции создаётся новый Order (статус NEW) и его
 * элементы: для каждого входного DTO (без id) — новый OrderItem с
 * товаром, количеством и ценой. Обратная ссылка item.setOrder(order)
 * и добавление в коллекцию управляемого Order обязательны — сохранение
 * элементов делает cascade маппинга Order.items.
 *
 * Контракт (см. tasks/37-aggregate-consistency/README.md): сервис
 * com.example.jpalab.service.OrderAggregateService (бин
 * 'orderAggregateService'), метод
 *   Long createOrder(List&lt;OrderItemDto&gt; items)
 * — возвращает id созданного заказа.
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения через
 * репозитории; реальное состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orderAggregateService' нет.
 */
@SpringBootTest
class TASK01Test {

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
    void createsOrderWithItems() {
        Long p1 = saveProduct("T37-01-P1", "10.00");
        Long p2 = saveProduct("T37-01-P2", "5.00");

        Long orderId = TaskTestSupport.invoke(requireService(),
                "createOrder", new Class<?>[]{List.class},
                List.of(
                        new OrderItemDto(null, p1, 2, new BigDecimal("10.00")),
                        new OrderItemDto(null, p2, 1, new BigDecimal("5.00"))));

        assertThat(orderId).as("метод возвращает id созданного заказа").isNotNull();
        assertThat(jdbc.queryForObject(
                        "select count(*) from orders where id = ?", Integer.class, orderId))
                .as("строка заказа создана").isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "select status from orders where id = ?", String.class, orderId))
                .as("новый заказ имеет статус NEW").isEqualTo("NEW");

        List<Object[]> rows = itemsOf(orderId);
        assertThat(rows).as("в БД ровно два элемента заказа").hasSize(2);
        expectItem(rows.get(0), p1, 2, "10.00");
        expectItem(rows.get(1), p2, 1, "5.00");
    }
}
