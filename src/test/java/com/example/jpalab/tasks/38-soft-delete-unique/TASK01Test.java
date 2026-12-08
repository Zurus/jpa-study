package com.example.jpalab.tasks.t38;

import com.example.jpalab.entity.User;
import com.example.jpalab.repository.UserRepository;
import com.example.jpalab.sql.SqlCapture;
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

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 38, задание 01 (1/10): soft-deleted User остаётся в БД —
 * soft delete отправляет UPDATE (установка deleted), а не DELETE;
 * физическая строка сохраняется с deleted = true.
 */
@SpringBootTest
class TASK01Test {

    private static final Pattern UPDATE_USERS = Pattern.compile(
            "^update\\s+users\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern DELETE_USERS = Pattern.compile(
            "^delete\\s+from\\s+users\\b", Pattern.CASE_INSENSITIVE);

    @Autowired
    private UserRepository userRepository;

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
        jdbc.update("delete from user_subscriptions");
        jdbc.update("delete from users");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("softDeleteUniqueService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'softDeleteUniqueService'. Создайте @Service "
                    + "com.example.jpalab.service.SoftDeleteUniqueService в src/main/java "
                    + "(стартовый код — в README и TASK-01 темы 38).", e);
        }
    }

    private Long createUser(String email, String username) {
        return tx.execute(status ->
                userRepository.save(new User(email, username)).getId());
    }

    private List<String> capture(Runnable action) {
        SqlCapture.start();
        try {
            action.run();
        } finally {
            SqlCapture.stop();
        }
        return SqlCapture.statements();
    }

    private static int count(List<String> sql, Pattern pattern) {
        int n = 0;
        for (String s : sql) {
            if (pattern.matcher(s.replaceAll("\\s+", " ").trim()).find()) {
                n++;
            }
        }
        return n;
    }

    @Test
    void softDeleteKeepsRowInDatabase() {
        Long id = createUser("T38-01-anna@ex.com", "T38-01-anna");

        List<String> sql = capture(() -> {
            Integer removed = TaskTestSupport.invoke(requireService(),
                    "softDeleteByEmail", new Class<?>[]{String.class},
                    "T38-01-anna@ex.com");
            assertThat(removed).as("метод должен вернуть 1 — один пользователь "
                    + "помечен логически удалённым").isEqualTo(1);
        });

        assertThat(count(sql, UPDATE_USERS))
                .as("soft delete — это UPDATE (установка deleted), "
                        + "найдено хотя бы одно выражение")
                .isGreaterThanOrEqualTo(1);
        assertThat(count(sql, DELETE_USERS))
                .as("физического DELETE FROM users быть не должно")
                .isZero();

        assertThat(jdbc.queryForObject("select count(*) from users where id = ?",
                Long.class, id)).as("строка осталась в БД").isEqualTo(1L);
        assertThat(jdbc.queryForObject("select deleted from users where id = ?",
                Boolean.class, id)).as("deleted = true").isTrue();
    }
}
