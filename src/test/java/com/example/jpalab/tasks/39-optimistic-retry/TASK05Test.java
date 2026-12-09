package com.example.jpalab.tasks.t39;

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
 * Тема 39, задание 05 (5/10): идемпотентная операция — «создай, если
 * отсутствует» (create-or-get по естественному ключу name). Повторный
 * вызов с теми же аргументами НЕ создаёт дубля и не меняет состояние:
 * возвращается та же строка. Операция идемпотентна по своей природе —
 * повтор безопасен без какого-либо idempotency-ключа.
 */
@SpringBootTest
class TASK05Test {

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
        jdbc.update("delete from operation_logs");
        jdbc.update("delete from idempotency_records");
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T39-%')");
        jdbc.update("delete from products where name like 'T39-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("optimisticRetryService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'optimisticRetryService'. Создайте @Service "
                    + "com.example.jpalab.service.OptimisticRetryService в src/main/java "
                    + "(стартовый код — в README и TASK-01 темы 39).", e);
        }
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void createOrGetIsIdempotent() {
        String name = "T39-05-widget";
        BigDecimal price = new BigDecimal("42.00");

        Map<String, Object> first = TaskTestSupport.invoke(requireService(),
                "idempotentCreateReport",
                new Class<?>[]{String.class, BigDecimal.class},
                name, price);

        assertThat(first).as("idempotentCreateReport должна вернуть Map с ключами "
                + "created / id / rowCountByName / price").isNotNull();
        assertThat(first.get("created"))
                .as("первый вызов — создаёт товар").isEqualTo(true);
        Long id = ((Number) first.get("id")).longValue();
        assertThat(id).as("созданной строке назначен id").isPositive();
        assertThat(asLong(first.get("rowCountByName")))
                .as("по имени теперь ровно одна строка").isEqualTo(1L);
        assertThat((BigDecimal) first.get("price")).isEqualByComparingTo("42.00");

        Map<String, Object> second = TaskTestSupport.invoke(requireService(),
                "idempotentCreateReport",
                new Class<?>[]{String.class, BigDecimal.class},
                name, price);

        assertThat(second.get("created"))
                .as("второй вызов с теми же аргументами — НЕ создаёт").isEqualTo(false);
        assertThat(((Number) second.get("id")).longValue())
                .as("возвращён тот же id, что и у первого вызова").isEqualTo(id);
        assertThat(asLong(second.get("rowCountByName")))
                .as("дублей нет — по имени по-прежнему одна строка").isEqualTo(1L);
        assertThat((BigDecimal) second.get("price")).isEqualByComparingTo("42.00");

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from products where name = ?", Long.class, name))
                .as("в БД ровно одна строка с этим именем").isEqualTo(1L);
        assertThat(jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, id))
                .as("price = 42.00").isEqualByComparingTo("42.00");
    }
}
