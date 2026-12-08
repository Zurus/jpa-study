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
 * Тема 38, задание 07 (7/10): альтернативная стратегия уникальности —
 * при soft delete email обнуляется (NULL): NULL не конфликтуют между
 * собой в UNIQUE-колонке, значение email освобождается, и новый
 * пользователь может сразу занять его. Уникальность де-факто —
 * только среди активных записей.
 */
@SpringBootTest
class TASK07Test {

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
    void softDeleteReleasingEmailFreesValue() {
        Long aId = createUser("T38-07-anna@ex.com", "T38-07-anna");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "softDeleteReleasingEmailReport", new Class<?>[]{String.class, String.class},
                "T38-07-anna@ex.com", "T38-07-anna2");

        assertThat(report).as("softDeleteReleasingEmailReport должна вернуть Map с ключами "
                + "emailReleased / oldId / oldEmailAfterDelete / newId / "
                + "activeByEmail / deletedByEmail").isNotNull();
        assertThat(report.get("emailReleased"))
                .as("email освобождён: новый пользователь с ним создан")
                .isEqualTo(true);
        assertThat(report.get("oldId"))
                .as("старая строка сохранила id").isEqualTo(aId);
        assertThat(report.get("oldEmailAfterDelete"))
                .as("email на удалённой строке обнулён (NULL)")
                .isNull();
        assertThat(report.get("newId"))
                .as("новый пользователь создан (другой id)")
                .isNotNull()
                .isNotEqualTo(aId);
        assertThat(report.get("activeByEmail"))
                .as("активных с этим email — 1 (новый)")
                .isEqualTo(1L);
        assertThat(report.get("deletedByEmail"))
                .as("удалённых с этим email — 0 (у старой строки email = NULL)")
                .isEqualTo(0L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from users where id = ?", Long.class, aId))
                .as("старая строка физически на месте").isEqualTo(1L);
        assertThat(jdbc.queryForObject(
                "select deleted from users where id = ?", Boolean.class, aId))
                .as("старая строка удалена логически").isTrue();
        assertThat(jdbc.queryForObject(
                "select email from users where id = ?", String.class, aId))
                .as("email старой строки = NULL").isNull();
        assertThat(jdbc.queryForObject(
                "select count(*) from users where email = 'T38-07-anna@ex.com' and deleted = false",
                Long.class)).as("активная строка с email — ровно 1").isEqualTo(1L);
    }
}
