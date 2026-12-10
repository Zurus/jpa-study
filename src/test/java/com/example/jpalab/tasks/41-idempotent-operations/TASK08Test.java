package com.example.jpalab.tasks.t41;

import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 41, задание 08 (8/10): конкурентный upsert. Два потока в своих
 * транзакциях upsert'ят один ключ с разными payload'ами;
 * UNIQUE-ограничение оставляет ровно одну строку, оба потока
 * завершаются с результатом, финальное состояние — согласованная
 * пара одного из двух payload'ов.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK08Test {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where external_sku like 'T41-%'");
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

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    private static boolean pairEquals(Object name, Object price, String n, BigDecimal p) {
        return n.equals(String.valueOf(name))
                && new BigDecimal(String.valueOf(price)).compareTo(p) == 0;
    }

    @Test
    void concurrentUpsertLeavesExactlyOneRow() {
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "concurrentUpsertReport",
                new Class<?>[]{String.class, String.class, String.class, String.class, String.class},
                "T41-08-sku", "T41-08-a", "11.00", "T41-08-b", "22.00");
        assertThat(r).as("concurrentUpsertReport возвращает Map с ключами "
                + "succeededThreads / unhandledFailures / skuRowCount / finalName / finalPrice")
                .isNotNull();
        assertThat(asLong(r.get("succeededThreads")))
                .as("оба потока завершились с результатом").isEqualTo(2L);
        assertThat(asLong(r.get("unhandledFailures")))
                .as("необработанных сбоев нет").isEqualTo(0L);
        assertThat(asLong(r.get("skuRowCount")))
                .as("с ключом ровно одна строка").isEqualTo(1L);

        Object finalName = r.get("finalName");
        Object finalPrice = r.get("finalPrice");
        boolean isA = pairEquals(finalName, finalPrice, "T41-08-a", new BigDecimal("11.00"));
        boolean isB = pairEquals(finalName, finalPrice, "T41-08-b", new BigDecimal("22.00"));
        assertThat(isA || isB)
                .as("финальное состояние — согласованная пара одного из payload'ов "
                        + "(получено: " + finalName + " / " + finalPrice + ")")
                .isTrue();

        Integer rows = jdbc.queryForObject(
                "select count(*) from products where external_sku = ?",
                Integer.class, "T41-08-sku");
        assertThat(rows).as("в БД ровно одна строка с ключом — дубля нет").isEqualTo(1);
    }
}
