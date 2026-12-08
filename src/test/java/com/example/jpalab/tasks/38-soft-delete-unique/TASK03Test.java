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
 * Тема 38, задание 03 (3/10): обычный UNIQUE-констрейнт покрывает ВСЕ
 * физические строки — дубль email блокируется и среди активных, и
 * против логически удалённой строки (о флаге constraint не знает).
 */
@SpringBootTest
class TASK03Test {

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
    void uniqueConstraintCoversAllPhysicalRows() {
        createUser("T38-03-cat@ex.com", "T38-03-cat");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "uniquenessScopeReport", new Class<?>[]{String.class, String.class},
                "T38-03-cat@ex.com", "T38-03-cat2");

        assertThat(report).as("uniquenessScopeReport должна вернуть Map с ключами "
                + "activeDuplicateBlocked / deletedDuplicateBlocked / "
                + "activeByEmail / deletedByEmail").isNotNull();
        assertThat(report.get("activeDuplicateBlocked"))
                .as("второй АКТИВНЫЙ пользователь с тем же email создать нельзя — "
                        + "обычный UNIQUE действует и среди живых строк")
                .isEqualTo(true);
        assertThat(report.get("deletedDuplicateBlocked"))
                .as("после soft delete дубль блокируется уже удалённой строкой")
                .isEqualTo(true);
        assertThat(report.get("activeByEmail"))
                .as("в конце активных с этим email нет")
                .isEqualTo(0L);
        assertThat(report.get("deletedByEmail"))
                .as("логически удалённых — один")
                .isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from users where email = 'T38-03-cat@ex.com'",
                Long.class)).as("физических строк с этим email ровно 1").isEqualTo(1L);
        assertThat(jdbc.queryForObject(
                "select deleted from users where email = 'T38-03-cat@ex.com'",
                Boolean.class)).as("и это удалённая").isTrue();
    }
}
