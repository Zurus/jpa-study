package com.example.jpalab.tasks.t41;

import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 41, задание 01 (1/10): повторное создание Product с тем же
 * idempotency key. Первый вызов создаёт строку (created=true),
 * повторный вызов с тем же ключом возвращает существующую строку
 * (created=false), не создавая дубликата и не меняя её значений.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK01Test {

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

    private long rowCountBySku(String sku) {
        Long n = jdbc.queryForObject(
                "select count(*) from products where external_sku = ?", Long.class, sku);
        return n == null ? 0 : n;
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void repeatCreateWithSameKeyReturnsSameRow() {
        Object svc = requireService();

        Map<String, Object> first = TaskTestSupport.invoke(svc,
                "createProductByKeyReport",
                new Class<?>[]{String.class, String.class, String.class},
                "T41-01-sku", "T41-01-widget", "10.00");
        assertThat(first).as("createProductByKeyReport возвращает Map с ключами "
                + "created / productId / skuRowCount").isNotNull();
        assertThat(first.get("created")).as("первый вызов создаёт строку").isEqualTo(true);
        assertThat(first.get("productId")).as("id созданной строки").isNotNull();
        assertThat(asLong(first.get("skuRowCount")))
                .as("с ключом ровно одна строка").isEqualTo(1L);
        long firstId = asLong(first.get("productId"));

        Map<String, Object> second = TaskTestSupport.invoke(svc,
                "createProductByKeyReport",
                new Class<?>[]{String.class, String.class, String.class},
                "T41-01-sku", "T41-01-widget-2", "99.00");
        assertThat(second).isNotNull();
        assertThat(second.get("created"))
                .as("повторный вызов с тем же ключом ничего не создаёт").isEqualTo(false);
        assertThat(asLong(second.get("productId")))
                .as("повтор возвращает ту же строку").isEqualTo(firstId);
        assertThat(asLong(second.get("skuRowCount")))
                .as("дубликата нет: с ключом всё ещё одна строка").isEqualTo(1L);

        String name = jdbc.queryForObject(
                "select name from products where id = ?", String.class, firstId);
        String price = jdbc.queryForObject(
                "select price from products where id = ?", String.class, firstId);
        assertThat(name).as("повтор — не update: имя не изменилось").isEqualTo("T41-01-widget");
        assertThat(price).as("повтор — не update: цена не изменилась").isEqualTo("10.00");
        assertThat(rowCountBySku("T41-01-sku")).as("в БД ровно одна строка").isEqualTo(1);
    }
}
