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
 * Тема 41, задание 05 (5/10): повторный вызов после сбоя. Первая
 * попытка создаёт строку и «теряет ответ» (сбой после коммита);
 * повторный вызов с тем же ключом находит уже закоммиченную строку
 * и не создаёт дубликата.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK05Test {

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
    void retryAfterPhantomFailureDoesNotDuplicate() {
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "retryAfterFailureReport",
                new Class<?>[]{String.class, String.class, String.class},
                "T41-05-sku", "T41-05-widget", "10.00");
        assertThat(r).as("retryAfterFailureReport возвращает Map с ключами "
                + "firstAttemptFailed / retrySucceeded / sameId / skuRowCount")
                .isNotNull();
        assertThat(r.get("firstAttemptFailed"))
                .as("первая попытка «сбилась» для клиента (сбой после коммита)")
                .isEqualTo(true);
        assertThat(r.get("retrySucceeded")).as("повторный вызов успешен").isEqualTo(true);
        assertThat(r.get("sameId"))
                .as("повтор вернул строку первой попытки").isEqualTo(true);
        assertThat(asLong(r.get("skuRowCount")))
                .as("дубликата нет: одна строка с ключом").isEqualTo(1L);

        Integer rows = jdbc.queryForObject(
                "select count(*) from products where external_sku = ?",
                Integer.class, "T41-05-sku");
        assertThat(rows).as("в БД ровно одна строка").isEqualTo(1);
        String name = jdbc.queryForObject(
                "select name from products where external_sku = ?",
                String.class, "T41-05-sku");
        assertThat(name).as("строка создана первой попыткой").isEqualTo("T41-05-widget");
    }
}
