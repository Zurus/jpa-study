package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c12.LedgerEntry;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 12 (2/10): @Version без @EnableJpaAuditing.
 *
 * Сценарий: проводка бухгалтерского реестра ({@code LedgerEntry}) несёт
 * {@code @Version} и поле {@code updated_at} с @LastModifiedDate.
 * {@code @Version} работает (номер версии растёт), но auditing в этом
 * модуле не включён: после реального UPDATE колонка
 * {@code case12_ledger_entry.updated_at} остаётся пустой.
 *
 * Контекст кейса собирается БЕЗ основного класса приложения: модуль
 * «бухгалтерский реестр» живёт в {@code com.jpalabbugs.c12}, и всё,
 * что ему нужно, должно быть объявлено в его конфигурации
 * ({@code com.jpalabbugs.c12.LedgerConfig}).
 *
 * До исправления тест красный. Найди, чего не хватает модулю,
 * и исправь код в src/main/java/com/jpalabbugs/c12/. Тест менять нельзя.
 */
@SpringBootTest(classes = CASE12Test.IsolatedApp.class)
class CASE12Test {

    @Configuration
    @EnableAutoConfiguration(exclude = JpaRepositoriesAutoConfiguration.class)
    @EntityScan("com.jpalabbugs.c12")
    @ComponentScan("com.jpalabbugs.c12")
    static class IsolatedApp {
    }

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager em;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case12_ledger_entry");
    }

    @Test
    void versionIncrementsAndAuditingFillsUpdatedAt() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        Long id = tx.execute(status -> {
            LedgerEntry entry = new LedgerEntry(new BigDecimal("10.00"));
            em.persist(entry);
            return entry.getId();
        });

        tx.executeWithoutResult(status -> {
            LedgerEntry entry = em.find(LedgerEntry.class, id);
            entry.setAmount(new BigDecimal("20.00"));
        });

        Long version = jdbc.queryForObject(
                "select version from case12_ledger_entry where id = ?", Long.class, id);
        assertThat(version)
                .as("@Version: версия растёт после UPDATE")
                .isEqualTo(1L);

        LocalDateTime updatedAt = jdbc.queryForObject(
                "select updated_at from case12_ledger_entry where id = ?",
                LocalDateTime.class, id);
        assertThat(updatedAt)
                .as("auditing: после реального UPDATE колонка updated_at заполнена")
                .isNotNull();
    }
}
