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
 * Тема 43, задание 10 (10/10): ловушка «версия обновляется только у
 * изменённой строки». Обновление ТОЛЬКО элемента не двигает версию
 * корня (0 → 0), поэтому свежее обновление корня после этого
 * закоммичивается БЕЗ конфликта (строка orders не менялась).
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'orderVersionService'.
 */
@SpringBootTest
class TASK10Test {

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
    void childOnlyUpdateDoesNotInvalidateRootVersion() {
        Long productId = createProduct("T43-10-widget");
        Long orderId = createOrderWithItem("T43-10-order", productId, 1, "10.00");
        Long itemId = jdbc.queryForObject(
                "select id from order_items where order_id = ?", Long.class, orderId);
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "versionScopeTrapReport",
                new Class<?>[]{Long.class, Long.class, int.class, String.class},
                orderId, itemId, 9, "CONFIRMED");
        assertThat(r).as("versionScopeTrapReport возвращает Map с ключами "
                + "orderVersionBefore / orderVersionAfterChildUpdate / itemVersionBefore / "
                + "itemVersionAfter / rootRowUpdatedOnChildChange / rootUpdateAfterChildUpdate / "
                + "conflictOnRootUpdate / finalStatus")
                .isNotNull();
        assertThat(((Number) r.get("orderVersionBefore")).longValue())
                .as("версия корня до").isEqualTo(0L);
        assertThat(((Number) r.get("orderVersionAfterChildUpdate")).longValue())
                .as("версия корня после обновления элемента НЕ изменилась").isEqualTo(0L);
        assertThat(((Number) r.get("itemVersionBefore")).longValue())
                .as("версия элемента до").isEqualTo(0L);
        assertThat(((Number) r.get("itemVersionAfter")).longValue())
                .as("версия элемента после").isEqualTo(1L);
        assertThat(r.get("rootRowUpdatedOnChildChange"))
                .as("строка orders при обновлении элемента не обновлялась").isEqualTo(false);
        assertThat(r.get("rootUpdateAfterChildUpdate"))
                .as("обновление корня после обновления элемента закоммичено").isEqualTo(true);
        assertThat(r.get("conflictOnRootUpdate")).as("конфликта не было").isEqualTo(false);
        assertThat(r.get("finalStatus")).as("статус заказа").isEqualTo("CONFIRMED");

        Long rootVersion = jdbc.queryForObject(
                "select version from orders where id = ?", Long.class, orderId);
        assertThat(rootVersion).as("version корня в БД (после второго обновления)").isEqualTo(1L);
        Long itemVersion = jdbc.queryForObject(
                "select version from order_items where id = ?", Long.class, itemId);
        assertThat(itemVersion).as("version элемента в БД").isEqualTo(1L);
        Integer qty = jdbc.queryForObject(
                "select quantity from order_items where id = ?", Integer.class, itemId);
        assertThat(qty).as("quantity элемента в БД").isEqualTo(9);
        String status = jdbc.queryForObject(
                "select status from orders where id = ?", String.class, orderId);
        assertThat(status).as("статус в БД").isEqualTo("CONFIRMED");
    }
}
