package com.example.jpalab.tasks.t45;

import com.example.jpalab.service.ScenarioAccountIntegrityService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 48 (8/10): целостность данных без
 * ограничения.
 *
 * <p>Сценарий: номер расчётного счёта — уникальное
 * бизнес-значение. Сервис проверяет занятость номера перед
 * созданием, но «параллельные» процессы (скрипты миграции,
 * внешние интеграции) пишут в таблицу напрямую — мимо
 * сервиса (тема 12: ограничения как последняя линия защиты;
 * тема 38: уникальные ограничения). Контракт: дубликат
 * номера отклоняется НАДЁЖНО — защитой должна быть БД, а не
 * только код сервиса.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/entity/Case48Account.java})
 * и исправь его. Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE48Test {

    private static final String NUMBER = "T45-48-ACC";

    @Autowired
    private ScenarioAccountIntegrityService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case48_accounts where account_number = ?", NUMBER);
    }

    @Test
    void databaseRejectsDuplicateAccountNumber() {
        Long id = service.openAccount(NUMBER, new BigDecimal("100.00"));
        assertThat(id)
                .as("первое открытие счёта проходит")
                .isNotNull();

        assertThatThrownBy(() -> service.openAccount(NUMBER, new BigDecimal("0.00")))
                .as("повторное открытие через сервис отклоняется")
                .isInstanceOf(IllegalStateException.class);

        // «Параллельный» процесс пишет в таблицу напрямую,
        // минуя сервис: дубликат обязан отклонить сама БД.
        boolean rejected;
        try {
            jdbc.update(
                    "insert into case48_accounts (account_number, balance) values (?, ?)",
                    NUMBER, "0.00");
            rejected = false;
        } catch (DataAccessException e) {
            rejected = true;
        }
        assertThat(rejected)
                .as("БД отклоняет дубликат номера: UNIQUE-ограничение — последняя линия защиты")
                .isTrue();
    }
}
