package com.example.jpalab.tasks.t43;

import com.example.jpalab.dto.OrderItemDto;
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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 43, задание 09 (9/10): конфликт при синхронизации коллекции.
 * syncB стартовала на stale-снапшоте, syncA закоммитилась по
 * свежему состоянию; UPDATE корня syncB со stale-версией
 * отклоняется и весь diff syncB откатывается — итог = результат
 * syncA (2 элемента, total 35.00).
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'orderVersionService'.
 */
@SpringBootTest
class TASK09Test {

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
    void concurrentSyncLoserIsFullyRolledBack() {
        Long p1 = createProduct("T43-09-p1");
        Long p2 = createProduct("T43-09-p2");
        Long orderId = createOrderWithItem("T43-09-order", p1, 2, "10.00");
        Long itemIdA = jdbc.queryForObject(
                "select id from order_items where order_id = ?", Long.class, orderId);
        Object svc = requireService();

        // syncA (выигравшая): A обновлён (qty=3) + новый элемент (p2, 1 × 5.00)
        // → итог syncA: 2 элемента, total = 3×10.00 + 1×5.00 = 35.00
        List<OrderItemDto> syncA = List.of(
                new OrderItemDto(itemIdA, p1, 3, new BigDecimal("10.00")),
                new OrderItemDto(null, p2, 1, new BigDecimal("5.00")));
        // syncB (проигравшая): новый элемент (p1, 7 × 1.00) — против
        // stale-снапшота это создание 1 + удаление A = 2 операции
        List<OrderItemDto> syncB = List.of(
                new OrderItemDto(null, p1, 7, new BigDecimal("1.00")));

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "concurrentSyncReport",
                new Class<?>[]{Long.class, List.class, List.class},
                orderId, syncA, syncB);
        assertThat(r).as("concurrentSyncReport возвращает Map с ключами "
                + "exceptionName / winnerSync / loserSync / loserConflict / "
                + "finalItemCount / finalTotal / loserOperationsRolledBack")
                .isNotNull();
        assertThat(r.get("exceptionName")).as("имя пойманного исключения")
                .isEqualTo("ObjectOptimisticLockingFailureException");
        assertThat(r.get("winnerSync")).as("выигравшая синхронизация").isEqualTo("A");
        assertThat(r.get("loserSync")).as("проигравшая синхронизация").isEqualTo("B");
        assertThat(r.get("loserConflict")).as("конфликт у syncB пойман").isEqualTo(true);
        assertThat(((Number) r.get("finalItemCount")).longValue())
                .as("количество элементов = результату syncA").isEqualTo(2L);
        assertThat(((BigDecimal) r.get("finalTotal")).compareTo(new BigDecimal("35.00")))
                .as("totalAmount = пересчитанной сумме syncA").isEqualTo(0);
        assertThat(((Number) r.get("loserOperationsRolledBack")).longValue())
                .as("операции diff syncB, откатившихся при конфликте").isEqualTo(2L);

        Integer itemCount = jdbc.queryForObject(
                "select count(*) from order_items where order_id = ?", Integer.class, orderId);
        assertThat(itemCount).as("в БД ровно 2 элемента (результат syncA)").isEqualTo(2);
        BigDecimal total = jdbc.queryForObject(
                "select total_amount from orders where id = ?", BigDecimal.class, orderId);
        assertThat(total.compareTo(new BigDecimal("35.00"))).as("total_amount в БД").isEqualTo(0);
        Integer diff7 = jdbc.queryForObject(
                "select count(*) from order_items where order_id = ? and quantity = 7",
                Integer.class, orderId);
        assertThat(diff7).as("элемент syncB (qty=7) в БД отсутствует").isEqualTo(0);
        Long version = jdbc.queryForObject(
                "select version from orders where id = ?", Long.class, orderId);
        assertThat(version).as("version в БД").isEqualTo(1L);
    }
}
