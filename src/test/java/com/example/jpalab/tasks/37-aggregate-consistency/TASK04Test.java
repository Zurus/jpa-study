package com.example.jpalab.tasks.t37;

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
 * Тема 37, задание 04. Удаление исчезнувшего элемента: управляемый
 * Order загружается в транзакции, элемент вынимается из загруженной
 * коллекции items — orphanRemoval маппинга при flush выдаёт физический
 * DELETE строки. Заказ при этом остаётся (удаляется только элемент),
 * другие элементы заказа не трогаются. deleteById репозитория не
 * используется (контракт темы — только изменение управляемой коллекции).
 *
 * Контракт: метод сервиса
 *   void removeOrderItem(Long orderId, Long itemId)
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения; состояние
 * БД — native-SELECT. До реализации красный: бина 'orderAggregateService' нет.
 */
@SpringBootTest
class TASK04Test {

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

    @Test
    void removesItem() {
        Long p1 = saveProduct("T37-04-P1", "10.00");
        Long orderId = saveOrder();
        Long a = saveOrderItem(orderId, p1, 1, "10.00");
        Long b = saveOrderItem(orderId, p1, 2, "20.00");

        TaskTestSupport.invoke(requireService(),
                "removeOrderItem", new Class<?>[]{Long.class, Long.class},
                orderId, a);

        assertThat(itemIdsOf(orderId))
                .as("удалённый элемент исчез из БД, второй на месте")
                .containsExactly(b);
        assertThat(jdbc.queryForObject(
                        "select count(*) from orders where id = ?", Integer.class, orderId))
                .as("сам заказ не удалён").isEqualTo(1);
        assertThat(b).isNotEqualTo(a);
    }
}
