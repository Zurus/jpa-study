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
 * Тема 38, задание 10 (10/10): ловушка — уникальное значение занято
 * удалённой записью. Email «свободен» по активным записям, но занят
 * логически удалённой строкой: новый пользователь не создаётся.
 * Корректное разрешение в мире soft delete — восстановить старую
 * запись (restore), а не создавать дубль: тот же id, email сохранён.
 */
@SpringBootTest
class TASK10Test {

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
    void valueOccupiedByDeletedRowIsResolvedByRestore() {
        Long aId = createUser("T38-10-anna@ex.com", "T38-10-anna");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteByEmail", new Class<?>[]{String.class},
                "T38-10-anna@ex.com");
        assertThat(removed).as("сначала логически удаляем (email остаётся на строке)")
                .isEqualTo(1);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "emailTrapReport", new Class<?>[]{String.class, String.class},
                "T38-10-anna@ex.com", "T38-10-anna2");

        assertThat(report).as("emailTrapReport должна вернуть Map с ключами "
                + "occupiedByDeleted / newUserCreated / restored / restoredId / "
                + "emailPreserved / activeByEmailAfter").isNotNull();
        assertThat(report.get("occupiedByDeleted"))
                .as("диагноз: email занят логически удалённой строкой")
                .isEqualTo(true);
        assertThat(report.get("newUserCreated"))
                .as("новый пользователь не создан — UNIQUE заблокировал")
                .isEqualTo(false);
        assertThat(report.get("restored"))
                .as("разрешение: старая запись восстановлена")
                .isEqualTo(true);
        assertThat(report.get("restoredId"))
                .as("восстановлен тот же пользователь (id)")
                .isEqualTo(aId);
        assertThat(report.get("emailPreserved"))
                .as("email сохранён у восстановленной строки")
                .isEqualTo(true);
        assertThat(report.get("activeByEmailAfter"))
                .as("после разрешения активных с этим email — 1")
                .isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from users where email = 'T38-10-anna@ex.com'",
                Long.class)).as("строк с этим email ровно 1 — дубль не появился")
                .isEqualTo(1L);
        assertThat(jdbc.queryForObject(
                "select id from users where email = 'T38-10-anna@ex.com'", Long.class))
                .as("это старая строка, а не новая").isEqualTo(aId);
        assertThat(jdbc.queryForObject(
                "select deleted from users where id = ?", Boolean.class, aId))
                .as("строка снова активна").isFalse();
    }
}
