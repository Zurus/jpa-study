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
 * Тема 41, задание 03 (3/10): upsert Product по внешнему ключу.
 * Первый вызов — create-сторона (строка создана), повторный вызов с
 * тем же ключом — update-сторона: строка обновляется, остаётся одна.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK03Test {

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

    @Test
    void upsertUpdatesExistingRowByExternalKey() {
        Object svc = requireService();
        Class<?>[] sig = {String.class, String.class, String.class};

        Map<String, Object> created = TaskTestSupport.invoke(svc,
                "upsertProductReport", sig, "T41-03-sku", "T41-03-a", "10.00");
        assertThat(created).as("upsertProductReport возвращает Map с ключами "
                + "created / updated / skuRowCount / finalName / finalPrice").isNotNull();
        assertThat(created.get("created")).as("первый вызов — create-сторона").isEqualTo(true);
        assertThat(created.get("updated")).as("первый вызов — не update-сторона").isEqualTo(false);
        assertThat(asLong(created.get("skuRowCount"))).isEqualTo(1L);
        assertThat(created.get("finalName")).isEqualTo("T41-03-a");
        assertThat(toDecimal(created.get("finalPrice"))).isEqualByComparingTo("10.00");

        Map<String, Object> updated = TaskTestSupport.invoke(svc,
                "upsertProductReport", sig, "T41-03-sku", "T41-03-b", "20.00");
        assertThat(updated).isNotNull();
        assertThat(updated.get("created")).as("повтор — не create-сторона").isEqualTo(false);
        assertThat(updated.get("updated")).as("повтор — update-сторона").isEqualTo(true);
        assertThat(asLong(updated.get("skuRowCount")))
                .as("строка осталась одна").isEqualTo(1L);
        assertThat(updated.get("finalName")).isEqualTo("T41-03-b");
        assertThat(toDecimal(updated.get("finalPrice"))).isEqualByComparingTo("20.00");

        Integer rows = jdbc.queryForObject(
                "select count(*) from products where external_sku = ?",
                Integer.class, "T41-03-sku");
        assertThat(rows).as("в БД ровно одна строка с ключом").isEqualTo(1);
        String name = jdbc.queryForObject(
                "select name from products where external_sku = ?", String.class, "T41-03-sku");
        String price = jdbc.queryForObject(
                "select price from products where external_sku = ?", String.class, "T41-03-sku");
        assertThat(name).as("имя обновлено").isEqualTo("T41-03-b");
        assertThat(price).as("цена обновлена").isEqualTo("20.00");
    }

    private static BigDecimal toDecimal(Object o) {
        if (o instanceof BigDecimal bd) {
            return bd;
        }
        return new BigDecimal(String.valueOf(o));
    }
}
