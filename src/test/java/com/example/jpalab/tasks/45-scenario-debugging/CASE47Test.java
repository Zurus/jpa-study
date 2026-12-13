package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c47.Case47AuditEntry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.AuditingHandler;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 47 (7/10): auditing без @EnableJpaAuditing.
 *
 * <p>Сценарий: запись аудита платёжного шлюза
 * ({@code Case47AuditEntry}) несёт {@code @Version} и поле
 * {@code updated_at} с @LastModifiedDate. {@code @Version}
 * работает (номер версии растёт после UPDATE), но auditing в
 * этом модуле не включён: после реального UPDATE колонка
 * {@code case47_audit_entry.updated_at} остаётся пустой.</p>
 *
 * <p>Контекст кейса собирается БЕЗ основного класса
 * приложения: модуль «платёжный шлюз» живёт в
 * {@code com.jpalabbugs.c47}, и всё, что ему нужно, должно
 * быть объявлено в его конфигурации
 * ({@code com.jpalabbugs.c47.Case47Config}).</p>
 *
 * <p>До исправления тест красный. Найди, чего не хватает
 * модулю, и исправь код в
 * src/main/java/com/jpalabbugs/c47/. Тест менять нельзя.</p>
 */
@SpringBootTest(classes = CASE47Test.IsolatedApp.class)
class CASE47Test {

    @Configuration
    @EnableAutoConfiguration(exclude = JpaRepositoriesAutoConfiguration.class)
    @EntityScan("com.jpalabbugs.c47")
    @ComponentScan("com.jpalabbugs.c47")
    static class IsolatedApp {
    }

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager em;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case47_audit_entry");
    }

    @Test
    void auditUpdatedAtIsFilledAfterStatusChange() {
        // Конфигурация модуля: контекст кейса — только модуль c47,
        // и именно его конфигурация должна включать auditing.
        assertThat(applicationContext.getBeanNamesForType(AuditingHandler.class))
                .as("контекст модуля обязан содержать собственный AuditingHandler "
                        + "(auditing включается в конфигурации самого модуля)")
                .isNotEmpty();

        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        Long id = tx.execute(status -> {
            Case47AuditEntry entry = new Case47AuditEntry("T45-47-PENDING");
            em.persist(entry);
            return entry.getId();
        });

        // Смена статуса платежа — реальный UPDATE строки.
        tx.executeWithoutResult(status -> {
            Case47AuditEntry entry = em.find(Case47AuditEntry.class, id);
            entry.setCode("T45-47-SETTLED");
        });

        Long version = jdbc.queryForObject(
                "select version from case47_audit_entry where id = ?", Long.class, id);
        assertThat(version)
                .as("@Version: версия растёт после UPDATE")
                .isEqualTo(1L);

        LocalDateTime updatedAt = jdbc.queryForObject(
                "select updated_at from case47_audit_entry where id = ?",
                LocalDateTime.class, id);
        assertThat(updatedAt)
                .as("auditing: после реального UPDATE колонка updated_at заполнена")
                .isNotNull();
    }
}
