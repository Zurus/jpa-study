package com.example.jpalab.tasks.t38;

import com.example.jpalab.entity.User;
import com.example.jpalab.repository.UserRepository;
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

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 38, задание 08 (8/10): soft delete и уникальный username.
 * username — NOT NULL, NULL-стратегия неприменима: при soft delete
 * значение заменяется уникальным «надгробием» (tombstone, зависит от
 * строки), оригинальный username освобождается для нового
 * пользователя.
 */
@SpringBootTest
class TASK08Test {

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

    @Test
    void softDeleteReleasingUsernameFreesValue() {
        Long aId = createUser("T38-08-anna@ex.com", "T38-08-anna");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "softDeleteReleasingUsernameReport",
                new Class<?>[]{String.class, String.class},
                "T38-08-anna", "T38-08-new@ex.com");

        assertThat(report).as("softDeleteReleasingUsernameReport должна вернуть Map "
                + "с ключами usernameReleased / oldUsernameChanged / oldId / newId / "
                + "originalUsernameActive").isNotNull();
        assertThat(report.get("usernameReleased"))
                .as("оригинальный username освобождён: новый пользователь с ним создан")
                .isEqualTo(true);
        assertThat(report.get("oldUsernameChanged"))
                .as("username на удалённой строке заменён на уникальное tombstone")
                .isEqualTo(true);
        assertThat(report.get("oldId"))
                .as("старая строка сохранила id").isEqualTo(aId);
        assertThat(report.get("newId"))
                .as("новый пользователь создан (другой id)")
                .isNotNull()
                .isNotEqualTo(aId);
        assertThat(report.get("originalUsernameActive"))
                .as("активных с оригинальным username — 1 (новый)")
                .isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select deleted from users where id = ?", Boolean.class, aId))
                .as("старая строка удалена логически").isTrue();
        String oldUsername = jdbc.queryForObject(
                "select username from users where id = ?", String.class, aId);
        assertThat(oldUsername)
                .as("username старой строки — не NULL и не оригинальный")
                .isNotNull()
                .isNotEqualTo("T38-08-anna");
        assertThat(jdbc.queryForObject(
                "select count(*) from users where username = 'T38-08-anna' and deleted = false",
                Long.class)).as("активный с оригинальным username — ровно 1").isEqualTo(1L);
    }
}
