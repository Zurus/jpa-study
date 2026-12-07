package com.example.jpalab.tasks.t37;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderItemRepository;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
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
 * Тема 37, задание 10. Ловушка агрегата: изменение DETACHED-заказа.
 * tx1 — загрузить Order (инициализировав коллекцию items) и закрыть
 * транзакцию (заказ detached); ВНЕ сессии заменить содержимое его
 * коллекции в памяти (clear + новые transient-элементы из intendedItems)
 * — без merge; tx2 — нейтивно (native-SELECT) посчитать элементы заказа
 * в БД. Hibernate следит только за УПРАВЛЯЕМЫМИ инстансами: в памяти
 * коллекция «приняла» новый элемент (размер 1), DML не выполняется
 * (0 INSERT/UPDATE/DELETE), в БД по-прежнему старый элемент. Отчёт —
 * Object[]{inMemorySize, dbCount}.
 *
 * Контракт: метод сервиса
 *   Object[] detachedOrderModification(Long orderId, List&lt;OrderItemDto&gt; intendedItems)
 *
 * Тест НЕ транзакционный: сценарные транзакции — внутри метода
 * студента; SQL — SqlCapture; состояние БД — native-SELECT. До
 * реализации красный: бина 'orderAggregateService' нет.
 */
@SpringBootTest
class TASK10Test {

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

    private static long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    void detachedOrderNotSavedWithoutMerge() {
        Long p1 = saveProduct("T37-10-P1", "10.00");
        Long p2 = saveProduct("T37-10-P2", "5.00");
        Long orderId = saveOrder();
        Long a = saveOrderItem(orderId, p1, 1, "10.00");

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "detachedOrderModification", new Class<?>[]{Long.class, List.class},
                    orderId, List.of(
                            new OrderItemDto(null, p2, 1, new BigDecimal("5.00"))));
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("отчёт [inMemorySize, dbCount]").hasSize(2);
        assertThat(((Number) r[0]).intValue())
                .as("в памяти detached-коллекция «приняла» новый элемент")
                .isEqualTo(1);
        assertThat(((Number) r[1]).intValue())
                .as("БД не знает об изменении detached-коллекции (merge не было)")
                .isEqualTo(1);

        List<Long> ids = itemIdsOf(orderId);
        assertThat(ids).as("в БД по-прежнему только старый элемент A").containsExactly(a);
        List<Object[]> rows = itemsOf(orderId);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)[0]).isEqualTo(p1);

        assertThat(count(sql, "insert into order_items"))
                .as("изменение detached-коллекции DML не выполняет: " + sql).isZero();
        assertThat(count(sql, "update order_items")).isZero();
        assertThat(count(sql, "delete from order_items")).isZero();
        assertThat(count(sql, "insert into orders")).isZero();
        assertThat(count(sql, "update orders")).isZero();
    }
}
