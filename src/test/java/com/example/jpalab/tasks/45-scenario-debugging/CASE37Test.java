package com.example.jpalab.tasks.t45;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioOrderTotalService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 37 (7/10): aggregate consistency без атомарности.
 *
 * Сценарий: создание заказа с элементами — строка orders, элементы
 * order_items и totalAmount должны быть одной транзакционной
 * единицей. Входной список содержит валидный элемент и элемент с
 * несуществующим productId: сервис обязан упасть с
 * {@code IllegalArgumentException}, и в БД не должно остаться НИ
 * строки orders, НИ строк order_items (даже валидный элемент не
 * сохраняется «частично»). Сейчас каждая запись фиксируется своей
 * (авто-)транзакцией: ошибка на втором элементе оставляет в БД
 * заказ и первый элемент без totalAmount.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioOrderTotalService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE37Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioOrderTotalService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        List<Long> orderIds = jdbc.queryForList(
                "select distinct oi.order_id from order_items oi "
                        + "join products p on p.id = oi.product_id "
                        + "where p.name like 'T45-37-%'",
                Long.class);
        for (Long orderId : orderIds) {
            jdbc.update("delete from order_items where order_id = ?", orderId);
            jdbc.update("delete from orders where id = ?", orderId);
        }
        jdbc.update("delete from products where name like 'T45-37-%'");
    }

    @Test
    void failedCreateOrderLeavesNoPartialRows() {
        Product product = productRepository.save(Product.builder()
                .name("T45-37-P1")
                .price(new BigDecimal("10.00"))
                .stockQuantity(10)
                .build());

        int ordersBefore = jdbc.queryForObject("select count(*) from orders", Integer.class);
        int itemsBefore = jdbc.queryForObject("select count(*) from order_items", Integer.class);

        List<OrderItemDto> items = List.of(
                new OrderItemDto(null, product.getId(), 2, new BigDecimal("10.00")),
                new OrderItemDto(null, 999_999_999L, 1, new BigDecimal("5.00"))
        );

        assertThatThrownBy(() -> service.createOrder(items))
                .as("несуществующий productId ⇒ IllegalArgumentException")
                .isInstanceOf(IllegalArgumentException.class);

        int ordersAfter = jdbc.queryForObject("select count(*) from orders", Integer.class);
        int itemsAfter = jdbc.queryForObject("select count(*) from order_items", Integer.class);
        assertThat(ordersAfter - ordersBefore)
                .as("заказ не должен сохраниться «частично»: новых строк orders нет")
                .isZero();
        assertThat(itemsAfter - itemsBefore)
                .as("заказ не должен сохраниться «частично»: новых строк order_items нет")
                .isZero();
    }
}
