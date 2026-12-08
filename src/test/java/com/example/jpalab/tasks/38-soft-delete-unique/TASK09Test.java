package com.example.jpalab.tasks.t38;

import com.example.jpalab.entity.User;
import com.example.jpalab.entity.UserSubscription;
import com.example.jpalab.repository.UserRepository;
import com.example.jpalab.repository.UserSubscriptionRepository;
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
 * Тема 38, задание 09 (9/10): soft delete и уникальный внешний ключ.
 * Подписка (user_id — UNIQUE FK) переживает логическое удаление
 * «родителя»: строка остаётся, FK по-прежнему разрешается, потому что
 * физическая строка пользователя не стёрта. Новый пользователь с тем
 * же email (email освобождён) получает СВОЮ подписку — уникальное
 * ограничение по user_id не конфликтует: разные родительские id.
 */
@SpringBootTest
class TASK09Test {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserSubscriptionRepository subscriptionRepository;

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

    private Long createSubscription(Long userId, String plan) {
        User owner = userRepository.findById(userId).orElseThrow();
        return tx.execute(status ->
                subscriptionRepository.save(new UserSubscription(owner, plan)).getId());
    }

    @Test
    void softDeleteKeepsUniqueFkIntegrity() {
        Long aId = createUser("T38-09-anna@ex.com", "T38-09-anna");
        Long s1Id = createSubscription(aId, "PRO");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "uniqueFkReport", new Class<?>[]{String.class, String.class, String.class},
                "T38-09-anna@ex.com", "T38-09-anna2", "BUSINESS");

        assertThat(report).as("uniqueFkReport должна вернуть Map с ключами "
                + "oldSubscriptionSurvives / fkPointsToSoftDeletedUser / "
                + "newSubscriptionCreated / subscriptionsTotal / uniqueFkOk")
                .isNotNull();
        assertThat(report.get("oldSubscriptionSurvives"))
                .as("старая подписка осталась в БД (soft delete родителя её не тронул)")
                .isEqualTo(true);
        assertThat(report.get("fkPointsToSoftDeletedUser"))
                .as("FK старой подписки указывает на логически удалённого пользователя — "
                        + "ссылка валидна, строка-родитель не стёрта")
                .isEqualTo(true);
        assertThat(report.get("newSubscriptionCreated"))
                .as("новый пользователь с тем же email получил свою подписку")
                .isEqualTo(true);
        assertThat(report.get("subscriptionsTotal"))
                .as("всего подписок — 2").isEqualTo(2L);
        assertThat(report.get("uniqueFkOk"))
                .as("уникальный FK соблюдён: у каждой подписки свой родитель")
                .isEqualTo(true);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select user_id from user_subscriptions where id = ?", Long.class, s1Id))
                .as("FK старой подписки — старый пользователь").isEqualTo(aId);
        assertThat(jdbc.queryForObject(
                "select plan from user_subscriptions where id = ?", String.class, s1Id))
                .as("план старой подписки не изменился").isEqualTo("PRO");
        assertThat(jdbc.queryForObject(
                "select deleted from users where id = ?", Boolean.class, aId))
                .as("родитель старой подписки удалён логически").isTrue();
        assertThat(jdbc.queryForObject(
                "select count(*) from user_subscriptions", Long.class))
                .as("всего подписок 2").isEqualTo(2L);
        Long newOwnerId = jdbc.queryForObject(
                "select user_id from user_subscriptions where plan = 'BUSINESS'", Long.class);
        Long bActiveId = jdbc.queryForObject(
                "select id from users where email = 'T38-09-anna@ex.com' and deleted = false",
                Long.class);
        assertThat(newOwnerId)
                .as("новая подписка принадлежит новому активному пользователю")
                .isEqualTo(bActiveId);
        assertThat(newOwnerId).isNotEqualTo(aId);
    }
}
