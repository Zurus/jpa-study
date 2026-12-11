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
 * Тема 43, задание 04 (4/10): конфликт при одновременном обновлении
 * OrderItem. Stale-UPDATE строки элемента отклоняется, выигравшее
 * quantity остаётся, версия элемента = w0+1, версия корня не
 * затрагивается.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'orderVersionService'.
 */
@SpringBootTest
class TASK04Test {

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
    void staleItemUpdateLosesWithConflict() {
        Long productId = createProduct("T43-04-widget");
        Long orderId = createOrderWithItem("T43-04-order", productId, 2, "10.00");
        Long itemId = jdbc.queryForObject(
                "select id from order_items where order_id = ?", Long.class, orderId);
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "itemUpdateConflictReport",
                new Class<?>[]{Long.class, int.class, int.class},
                itemId, 7, 3);
        assertThat(r).as("itemUpdateConflictReport возвращает Map с ключами "
                + "exceptionName / conflictDetected / winnerQtyKept / staleQtyLost / "
                + "finalVersion / rootVersionUnchanged")
                .isNotNull();
        assertThat(r.get("exceptionName")).as("имя пойманного исключения")
                .isEqualTo("ObjectOptimisticLockingFailureException");
        assertThat(r.get("conflictDetected")).as("конфликт версии пойман").isEqualTo(true);
        assertThat(r.get("winnerQtyKept")).as("выигравшее quantity в БД").isEqualTo(true);
        assertThat(r.get("staleQtyLost")).as("stale-quantity отброшен").isEqualTo(true);
        assertThat(((Number) r.get("finalVersion")).longValue())
                .as("версия элемента = w0+1").isEqualTo(1L);
        assertThat(r.get("rootVersionUnchanged")).as("версия корня не затрагивалась").isEqualTo(true);

        Integer qty = jdbc.queryForObject(
                "select quantity from order_items where id = ?", Integer.class, itemId);
        assertThat(qty).as("quantity в БД (выигравший)").isEqualTo(7);
        Long itemVersion = jdbc.queryForObject(
                "select version from order_items where id = ?", Long.class, itemId);
        assertThat(itemVersion).as("version элемента в БД").isEqualTo(1L);
        Long rootVersion = jdbc.queryForObject(
                "select version from orders where id = ?", Long.class, orderId);
        assertThat(rootVersion).as("version корня в БД не изменилась").isEqualTo(0L);
    }
}
