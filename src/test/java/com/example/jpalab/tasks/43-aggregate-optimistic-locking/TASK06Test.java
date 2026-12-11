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
 * Тема 43, задание 06 (6/10): конфликт при удалении OrderItem.
 * Лоузер удаляет элемент на stale-снапшоте (orphanRemoval) и
 * пересчитывает total; UPDATE корня со stale-версией отклоняется,
 * DELETE элемента откатывается — элемент в БД остался.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'orderVersionService'.
 */
@SpringBootTest
class TASK06Test {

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
    void staleRemoveItemRollsBackOnConflict() {
        Long p1 = createProduct("T43-06-p1");
        Long orderId = createOrderWithItem("T43-06-order", p1, 2, "10.00");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "removeItemConflictReport",
                new Class<?>[]{Long.class, String.class},
                orderId, "CONFIRMED");
        assertThat(r).as("removeItemConflictReport возвращает Map с ключами "
                + "exceptionName / conflictDetected / itemStillExists / "
                + "totalUnchanged / winnerStatusKept / finalVersion")
                .isNotNull();
        assertThat(r.get("exceptionName")).as("имя пойманного исключения")
                .isEqualTo("ObjectOptimisticLockingFailureException");
        assertThat(r.get("conflictDetected")).as("конфликт версии пойман").isEqualTo(true);
        assertThat(r.get("itemStillExists")).as("удаление элемента откатилось").isEqualTo(true);
        assertThat(r.get("totalUnchanged")).as("totalAmount лоузера не прижился").isEqualTo(true);
        assertThat(r.get("winnerStatusKept")).as("статус выигравшей стороны в БД").isEqualTo(true);
        assertThat(((Number) r.get("finalVersion")).longValue())
                .as("версия корня = v0+1").isEqualTo(1L);

        Integer itemCount = jdbc.queryForObject(
                "select count(*) from order_items where order_id = ?", Integer.class, orderId);
        assertThat(itemCount).as("элемент в БД остался").isEqualTo(1);
        BigDecimal total = jdbc.queryForObject(
                "select total_amount from orders where id = ?", BigDecimal.class, orderId);
        assertThat(total.compareTo(new BigDecimal("20.00"))).as("totalAmount в БД").isEqualTo(0);
        String status = jdbc.queryForObject(
                "select status from orders where id = ?", String.class, orderId);
        assertThat(status).as("статус в БД").isEqualTo("CONFIRMED");
        Long version = jdbc.queryForObject(
                "select version from orders where id = ?", Long.class, orderId);
        assertThat(version).as("version в БД").isEqualTo(1L);
    }
}
