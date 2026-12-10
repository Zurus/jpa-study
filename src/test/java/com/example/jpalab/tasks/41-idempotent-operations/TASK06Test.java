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
 * Тема 41, задание 06 (6/10): идемпотентное обновление. set-семантика
 * («price = value») сходится при повторных применениях (все состояния
 * равны value), delta-семантика («price = price + value») расходится
 * (10 + 3×20 = 70).
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK06Test {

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

    private static BigDecimal toDecimal(Object o) {
        if (o instanceof BigDecimal bd) {
            return bd;
        }
        return new BigDecimal(String.valueOf(o));
    }

    @Test
    void setConvergesDeltaDiverges() {
        Long setId = createProduct("T41-06-set", "10.00");
        Long deltaId = createProduct("T41-06-delta", "10.00");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "idempotentUpdateReport",
                new Class<?>[]{Long.class, Long.class, String.class},
                setId, deltaId, "20.00");
        assertThat(r).as("idempotentUpdateReport возвращает Map с ключами "
                + "applications / setFinalPrice / setIdempotent / deltaFinalPrice / deltaIdempotent")
                .isNotNull();
        assertThat(asLong(r.get("applications")))
                .as("каждая операция применена трижды").isEqualTo(3L);
        assertThat(toDecimal(r.get("setFinalPrice")))
                .as("set: итог равен установившему значению").isEqualByComparingTo("20.00");
        assertThat(r.get("setIdempotent"))
                .as("set-семантика идемпотентна").isEqualTo(true);
        assertThat(toDecimal(r.get("deltaFinalPrice")))
                .as("delta: 10 + 3 × 20 = 70").isEqualByComparingTo("70.00");
        assertThat(r.get("deltaIdempotent"))
                .as("delta-семантика не идемпотентна").isEqualTo(false);

        String setPrice = jdbc.queryForObject(
                "select price from products where id = ?", String.class, setId);
        String deltaPrice = jdbc.queryForObject(
                "select price from products where id = ?", String.class, deltaId);
        assertThat(setPrice).as("в БД у setId цена 20.00").isEqualTo("20.00");
        assertThat(deltaPrice).as("в БД у deltaId цена 70.00").isEqualTo("70.00");
    }
}
