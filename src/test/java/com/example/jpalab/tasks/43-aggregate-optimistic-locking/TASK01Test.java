package com.example.jpalab.tasks.t43;

import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.entity.OrderStatus;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 43, задание 01 (1/10): @Version на Order. Обновление корня
 * агрегата в одной транзакции инкрементирует orders.version:
 * 0 → 1; статус меняется.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'orderVersionService'.
 */
@SpringBootTest
class TASK01Test {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from order_items where order_id in "
                + "(select id from orders where client_order_id like 'T43-%')");
        jdbc.update("delete from orders where client_order_id like 'T43-%'");
        jdbc.update("delete from products where name like 'T43-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("orderVersionService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'orderVersionService'. Создайте @Service com.example.jpalab.service.OrderVersionService "
                    + "в src/main/java (стартовый код — в README и TASK-01 темы 43).", e);
        }
    }

    private Long createProduct(String name) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(BigDecimal.TEN);
        p.setStockQuantity(100);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private Long createOrderWithItem(String clientOrderId, Long productId, int qty, String price) {
        return tx.execute(s -> {
            Order o = Order.builder().clientOrderId(clientOrderId).status(OrderStatus.NEW)
                    .totalAmount(new BigDecimal(price).multiply(BigDecimal.valueOf(qty))).build();
            OrderItem it = OrderItem.builder().product(productRepository.getReferenceById(productId))
                    .quantity(qty).price(new BigDecimal(price)).order(o).build();
            o.getItems().add(it);
            return orderRepository.save(o).getId();
        });
    }

    @Test
    void orderVersionIncrementsOnStatusUpdate() {
        Long productId = createProduct("T43-01-widget");
        Long orderId = createOrderWithItem("T43-01-order", productId, 2, "10.00");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "orderVersionReport",
                new Class<?>[]{Long.class, String.class},
                orderId, "CONFIRMED");
        assertThat(r).as("orderVersionReport возвращает Map с ключами "
                + "versionBefore / versionAfter / incremented / statusChanged")
                .isNotNull();
        assertThat(((Number) r.get("versionBefore")).longValue())
                .as("версия корня до обновления").isEqualTo(0L);
        assertThat(((Number) r.get("versionAfter")).longValue())
                .as("версия корня после коммита").isEqualTo(1L);
        assertThat(r.get("incremented")).as("версия выросла ровно на 1").isEqualTo(true);
        assertThat(r.get("statusChanged")).as("статус в БД изменён").isEqualTo(true);

        String status = jdbc.queryForObject(
                "select status from orders where id = ?", String.class, orderId);
        assertThat(status).as("статус в БД").isEqualTo("CONFIRMED");
        Long version = jdbc.queryForObject(
                "select version from orders where id = ?", Long.class, orderId);
        assertThat(version).as("version в БД").isEqualTo(1L);
    }
}
