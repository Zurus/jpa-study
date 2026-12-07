package com.example.jpalab.tasks.t37;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.entity.Product;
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
 * Тема 37, задание 09. Атомарность агрегата: заказ и его элементы —
 * одна транзакционная единица. Входная коллекция содержит валидный
 * элемент (существующий товар) и элемент с несуществующим productId:
 * сервис обязан проверить существование ВСЕХ productIds (до flush) и
 * бросить IllegalArgumentException — транзакция откатывается, в БД не
 * остаётся ни строки orders, ни строк order_items (даже валидный
 * элемент не сохраняется «частично»).
 *
 * Контракт: тот же метод
 *   Long createOrder(List&lt;OrderItemDto&gt; items)
 * — несуществующий productId ⇒ IllegalArgumentException, полного отката.
 *
 * Тест НЕ транзакционный: контроль — глобальные COUNT до/после (другие
 * строки orders/order_items в БД допустимы, измеряется дельта).
 * До реализации красный: бина 'orderAggregateService' нет.
 */
@SpringBootTest
class TASK09Test {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ProductRepository productRepository;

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

    @Test
    void invalidProductRollsBackWholeOrder() {
        Long p1 = saveProduct("T37-09-P1", "10.00");
        Integer ordersBefore = jdbc.queryForObject("select count(*) from orders", Integer.class);
        Integer itemsBefore = jdbc.queryForObject("select count(*) from order_items", Integer.class);

        assertThatThrownBy(() -> TaskTestSupport.invoke(requireService(),
                "createOrder", new Class<?>[]{List.class},
                List.of(
                        new OrderItemDto(null, p1, 1, new BigDecimal("10.00")),
                        new OrderItemDto(null, 999_999L, 1, new BigDecimal("5.00")))))
                .as("несуществующий productId отклоняется до commit")
                .isInstanceOf(IllegalArgumentException.class);

        Integer ordersAfter = jdbc.queryForObject("select count(*) from orders", Integer.class);
        Integer itemsAfter = jdbc.queryForObject("select count(*) from order_items", Integer.class);
        assertThat(ordersAfter)
                .as("атомарность: заказ не создан (ни целиком, ни частично)")
                .isEqualTo(ordersBefore);
        assertThat(itemsAfter)
                .as("атомарность: ни один элемент не сохранён")
                .isEqualTo(itemsBefore);
    }
}
