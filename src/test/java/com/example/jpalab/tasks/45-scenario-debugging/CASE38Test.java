package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.User;
import com.example.jpalab.service.ScenarioAccountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 38 (8/10): soft delete и уникальный email.
 *
 * Сценарий: учётные записи удаляются «логически» (флаг deleted,
 * физическая строка остаётся в таблице). Контракт: email —
 * UNIQUE-колонка, и после soft delete он должен ОСВОБОЖДАТЬСЯ —
 * новый пользователь с тем же email обязан создаваться. Сейчас
 * «удалённая» запись продолжает занимать email: UNIQUE-ограничение
 * «помнит» tombstone, и создание нового пользователя с тем же
 * email падает нарушением уникальности.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioAccountService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE38Test {

    private static final String EMAIL = "user@t45-38.test";

    @Autowired
    private ScenarioAccountService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from users where email = ?", EMAIL);
        jdbc.update("delete from users where username like 'T45-38-%'");
    }

    @Test
    void emailCanBeReusedAfterSoftDelete() {
        User first = service.create(EMAIL, "T45-38-U1");
        service.softDelete(first.getId());

        // «Новый» пользователь с тем же email должен создаваться.
        User second = service.create(EMAIL, "T45-38-U2");
        assertThat(second.getId())
                .as("второй пользователь создан")
                .isNotEqualTo(first.getId());

        Integer activeWithSameEmail = jdbc.queryForObject(
                "select count(*) from users where email = ? and deleted = false",
                Integer.class, EMAIL);
        assertThat(activeWithSameEmail)
                .as("email держит только активный пользователь")
                .isEqualTo(1);

        Integer tombstones = jdbc.queryForObject(
                "select count(*) from users where username like 'T45-38-%' and deleted = true",
                Integer.class);
        assertThat(tombstones)
                .as("«удалённая» запись физически остаётся в таблице (soft delete)")
                .isEqualTo(1);
    }
}
