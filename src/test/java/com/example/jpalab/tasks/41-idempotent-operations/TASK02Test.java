package com.example.jpalab.tasks.t41;

import com.example.jpalab.entity.Product;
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
 * Тема 41, задание 02 (2/10): повторное создание Order с тем же
 * idempotency key. Первый вызов создаёт заказ с одним элементом
 * (created=true), повторный вызов возвращает существующий заказ
 * (created=false), не дублируя ни заказ, ни его элементы.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK02Test {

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
                + "(select id from orders where client_order_id like 'T41-%')");
        jdbc.update("delete from orders where client_order_id like 'T41-%'");
        jdbc.update("delete from products where name like 'T41-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("idempotentOperationsService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'idempotentOperationsService'. Создайте @Service "
                    + "com.example.jpalab.service.IdempotentOperationsService в src/main/java "
                    + "(стартовый код — в README и TASK-01 темы 41).", e);
        }
    }

    private Long createProduct(String name, String price) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(new BigDecimal(price));
        p.setStockQuantity(0);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void repeatCreateOrderWithSameKeyReturnsSameOrder() {
        Long productId = createProduct("T41-02-widget", "5.00");
        Object svc = requireService();
        Class<?>[] sig = {String.class, Long.class, int.class};

        Map<String, Object> first = TaskTestSupport.invoke(svc,
                "createOrderByKeyReport", sig, "T41-02-order", productId, 2);
        assertThat(first).as("createOrderByKeyReport возвращает Map с ключами "
                + "created / orderId / orderRowCount / itemCount").isNotNull();
        assertThat(first.get("created")).as("первый вызов создаёт заказ").isEqualTo(true);
        assertThat(first.get("orderId")).as("id созданного заказа").isNotNull();
        assertThat(asLong(first.get("orderRowCount")))
                .as("с ключом ровно один заказ").isEqualTo(1L);
        assertThat(asLong(first.get("itemCount")))
                .as("у созданного заказа один элемент").isEqualTo(1L);
        long firstOrderId = asLong(first.get("orderId"));

        String total = jdbc.queryForObject(
                "select total_amount from orders where id = ?", String.class, firstOrderId);
        String status = jdbc.queryForObject(
                "select status from orders where id = ?", String.class, firstOrderId);
        assertThat(total).as("totalAmount = 5.00 * 2 = 10.00").isEqualTo("10.00");
        assertThat(status).as("статус созданного заказа NEW").isEqualTo("NEW");

        Map<String, Object> second = TaskTestSupport.invoke(svc,
                "createOrderByKeyReport", sig, "T41-02-order", productId, 2);
        assertThat(second).isNotNull();
        assertThat(second.get("created"))
                .as("повторный вызов с тем же ключом не создаёт заказ").isEqualTo(false);
        assertThat(asLong(second.get("orderId")))
                .as("повтор возвращает тот же заказ").isEqualTo(firstOrderId);
        assertThat(asLong(second.get("orderRowCount")))
                .as("дубля заказа нет").isEqualTo(1L);
        assertThat(asLong(second.get("itemCount")))
                .as("повтор не дублирует элементы заказа").isEqualTo(1L);

        Integer orderRows = jdbc.queryForObject(
                "select count(*) from orders where client_order_id = ?",
                Integer.class, "T41-02-order");
        Integer itemRows = jdbc.queryForObject(
                "select count(*) from order_items where order_id = ?",
                Integer.class, firstOrderId);
        assertThat(orderRows).as("в БД один заказ с ключом").isEqualTo(1);
        assertThat(itemRows).as("в БД один элемент заказа").isEqualTo(1);
    }
}
