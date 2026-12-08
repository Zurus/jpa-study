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
 * Тема 38, задание 05 (5/10): restore логически удалённого User —
 * UPDATE в обратную сторону: та же строка (тот же id), deleted = false,
 * данные (email) сохранены.
 */
@SpringBootTest
class TASK05Test {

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
    void restoreReturnsRowToActiveState() {
        Long id = createUser("T38-05-dmitry@ex.com", "T38-05-dmitry");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteByEmail", new Class<?>[]{String.class},
                "T38-05-dmitry@ex.com");
        assertThat(removed).as("сначала логически удаляем").isEqualTo(1);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "restoreByEmailReport", new Class<?>[]{String.class},
                "T38-05-dmitry@ex.com");

        assertThat(report).as("restoreByEmailReport должна вернуть Map с ключами "
                + "restored / id / deleted / email / activeByEmail").isNotNull();
        assertThat(report.get("restored"))
                .as("восстановление выполнено").isEqualTo(true);
        assertThat(report.get("id"))
                .as("id строки не изменился").isEqualTo(id);
        assertThat(report.get("deleted"))
                .as("после restore deleted = false").isEqualTo(false);
        assertThat(report.get("email"))
                .as("email сохранён").isEqualTo("T38-05-dmitry@ex.com");
        assertThat(report.get("activeByEmail"))
                .as("активных пользователей с этим email — снова 1").isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select count(*) from users where id = ?",
                Long.class, id)).as("строка та же, одна").isEqualTo(1L);
        assertThat(jdbc.queryForObject("select deleted from users where id = ?",
                Boolean.class, id)).as("deleted = false").isFalse();
        assertThat(jdbc.queryForObject("select email from users where id = ?",
                String.class, id)).as("email не потерян").isEqualTo("T38-05-dmitry@ex.com");
    }
}
