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
 * Тема 41, задание 04 (4/10): уникальное ограничение на idempotency key.
 * Прямой второй INSERT с тем же ключом (без get-or-check) отклонён
 * UNIQUE-ограничением как DataIntegrityViolationException, строка
 * с ключом осталась одна.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK04Test {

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
    void uniqueConstraintRejectsSecondInsertWithSameKey() {
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "uniqueKeyViolationReport",
                new Class<?>[]{String.class, String.class, String.class},
                "T41-04-sku", "T41-04-widget", "10.00");
        assertThat(r).as("uniqueKeyViolationReport возвращает Map с ключами "
                + "firstCreated / secondInsertRejected / exceptionName / skuRowCount")
                .isNotNull();
        assertThat(r.get("firstCreated")).as("первая строка создана").isEqualTo(true);
        assertThat(r.get("secondInsertRejected"))
                .as("прямой второй INSERT с тем же ключом отклонён").isEqualTo(true);
        assertThat(r.get("exceptionName"))
                .as("нарушение UNIQUE на границе Spring — DataIntegrityViolationException")
                .isEqualTo("DataIntegrityViolationException");
        assertThat(asLong(r.get("skuRowCount")))
                .as("после попытки строка с ключом одна").isEqualTo(1L);

        Integer rows = jdbc.queryForObject(
                "select count(*) from products where external_sku = ?",
                Integer.class, "T41-04-sku");
        assertThat(rows).as("в БД ровно одна строка с ключом — инвариант устоял").isEqualTo(1);
    }
}
