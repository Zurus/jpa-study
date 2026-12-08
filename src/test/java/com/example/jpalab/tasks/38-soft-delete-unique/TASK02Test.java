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
 * Тема 38, задание 02 (2/10): новый User с тем же email после soft
 * delete — обычный UNIQUE не знает про флаг deleted и блокирует
 * создание; попытка создания откатывается, удалённая строка остаётся.
 */
@SpringBootTest
class TASK02Test {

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
    void createWithSameEmailAfterSoftDeleteIsBlocked() {
        createUser("T38-02-boris@ex.com", "T38-02-boris");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteByEmail", new Class<?>[]{String.class},
                "T38-02-boris@ex.com");
        assertThat(removed).as("сначала логически удаляем пользователя").isEqualTo(1);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "createAfterSoftDeleteReport", new Class<?>[]{String.class, String.class},
                "T38-02-boris@ex.com", "T38-02-boris2");

        assertThat(report).as("createAfterSoftDeleteReport должна вернуть Map с ключами "
                + "created / violation / activeByEmail / deletedByEmail").isNotNull();
        assertThat(report.get("created"))
                .as("новый User с тем же email после soft delete создать нельзя")
                .isEqualTo(false);
        assertThat(report.get("violation"))
                .as("причина — нарушение UNIQUE-ограничения")
                .isEqualTo(true);
        assertThat(report.get("activeByEmail"))
                .as("активных пользователей с этим email нет")
                .isEqualTo(0L);
        assertThat(report.get("deletedByEmail"))
                .as("а логически удалённый — один")
                .isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from users where email = 'T38-02-boris@ex.com'",
                Long.class)).as("новая строка не создалась — всего 1").isEqualTo(1L);
        assertThat(jdbc.queryForObject(
                "select deleted from users where email = 'T38-02-boris@ex.com'",
                Boolean.class)).as("и это старая, удалённая").isTrue();
    }
}
