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
 * Тема 38, задание 06 (6/10): restore, когда активный User с тем же
 * email уже существует. email удалённой строки был освобождён
 * (обнулён) ранее, новый пользователь занял его; при восстановлении
 * старый email возвращать НЕЛЬЗЯ — конфликт, email остаётся NULL,
 * активный пользователь не затрагивается.
 */
@SpringBootTest
class TASK06Test {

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
    void restoreWithActiveUserHoldingSameEmail() {
        Long aId = createUser("T38-06-anna@ex.com", "T38-06-anna");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteByEmail", new Class<?>[]{String.class},
                "T38-06-anna@ex.com");
        assertThat(removed).as("сначала логически удаляем анну").isEqualTo(1);

        // Эмуляция «ручного» освобождения email на удалённой строке
        // (администратор/миграция), чтобы новый пользователь мог занять его:
        jdbc.update("update users set email = null where id = ?", aId);

        Long bId = createUser("T38-06-anna@ex.com", "T38-06-anna2");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "restoreReport", new Class<?>[]{long.class, String.class},
                aId, "T38-06-anna@ex.com");

        assertThat(report).as("restoreReport должна вернуть Map с ключами "
                + "restored / id / emailRestored / emailConflict / activeByEmail")
                .isNotNull();
        assertThat(report.get("restored"))
                .as("строка восстановлена (deleted = false)").isEqualTo(true);
        assertThat(report.get("id"))
                .as("восстановлена та же строка").isEqualTo(aId);
        assertThat(report.get("emailRestored"))
                .as("старый email возвращать нельзя — он занят активным пользователем")
                .isEqualTo(false);
        assertThat(report.get("emailConflict"))
                .as("конфликт email зафиксирован").isEqualTo(true);
        assertThat(report.get("activeByEmail"))
                .as("активных с этим email — 1 (новый пользователь)")
                .isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select deleted from users where id = ?",
                Boolean.class, aId)).as("строка A активна").isFalse();
        assertThat(jdbc.queryForObject("select email from users where id = ?",
                String.class, aId)).as("email у A остался NULL").isNull();
        assertThat(jdbc.queryForObject("select deleted from users where id = ?",
                Boolean.class, bId)).as("строка B (новый пользователь) цела").isFalse();
        assertThat(jdbc.queryForObject("select email from users where id = ?",
                String.class, bId)).as("B сохранил email").isEqualTo("T38-06-anna@ex.com");
    }
}
