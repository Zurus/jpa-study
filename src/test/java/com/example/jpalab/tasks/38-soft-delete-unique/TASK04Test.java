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
 * Тема 38, задание 04 (4/10): поиск только АКТИВНОГО User по email —
 * обычный finder (без @Where) видит и удалённые строки, сервис
 * обязан фильтровать флаг deleted.
 */
@SpringBootTest
class TASK04Test {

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
    void findActiveByEmailReturnsOnlyActiveUsers() {
        Long activeId = createUser("T38-04-anna@ex.com", "T38-04-anna");
        createUser("T38-04-boris@ex.com", "T38-04-boris");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteByEmail", new Class<?>[]{String.class},
                "T38-04-boris@ex.com");
        assertThat(removed).as("сначала логически удаляем бориса").isEqualTo(1);

        Map<String, Object> deletedReport = TaskTestSupport.invoke(requireService(),
                "findActiveByEmailReport", new Class<?>[]{String.class},
                "T38-04-boris@ex.com");
        assertThat(deletedReport).as("findActiveByEmailReport должна вернуть Map с "
                + "ключами activeId / activeCount / totalRowsByEmail").isNotNull();
        assertThat(deletedReport.get("activeId"))
                .as("активного пользователя с этим email нет — удалённый не вернуть")
                .isNull();
        assertThat(deletedReport.get("activeCount"))
                .as("число активных — 0").isEqualTo(0L);
        assertThat(deletedReport.get("totalRowsByEmail"))
                .as("а физических строк с этим email — 1 (удалённая)")
                .isEqualTo(1L);

        Map<String, Object> activeReport = TaskTestSupport.invoke(requireService(),
                "findActiveByEmailReport", new Class<?>[]{String.class},
                "T38-04-anna@ex.com");
        assertThat(activeReport.get("activeId"))
                .as("активного пользователя нашли по id")
                .isEqualTo(activeId);
        assertThat(activeReport.get("activeCount"))
                .as("число активных — 1").isEqualTo(1L);
        assertThat(activeReport.get("totalRowsByEmail"))
                .as("физических строк тоже 1").isEqualTo(1L);
    }
}
