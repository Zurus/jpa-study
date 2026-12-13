package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.User;
import com.example.jpalab.repository.UserRepository;
import com.example.jpalab.service.ScenarioUserRestoreService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 55 (5/10): soft delete и restore.
 *
 * <p>Soft delete — UPDATE флага {@code deleted} (строка остаётся
 * в таблице). Restore обязан вернуть ТЕ ЖУЮ строку: тот же id,
 * один единственный email в таблице, {@code deleted = false}.
 * Создание «восстановленной копии» — это дубль строки и нарушение
 * UNIQUE по email.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioUserRestoreService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE55Test {

    private static final String EMAIL = "user@t45-55.test";
    private static final String USERNAME = "t45-55-user";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ScenarioUserRestoreService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from users where username like 't45-55%'");
    }

    @Test
    void restoreReturnsSameRow() {
        User original = userRepository.save(new User(EMAIL, USERNAME));

        // «Логическое удаление»: флаг, строка остаётся в таблице.
        User softDeleted = userRepository.findById(original.getId()).orElseThrow();
        softDeleted.setDeleted(true);
        userRepository.save(softDeleted);

        Long restoredId = service.restoreByEmail(EMAIL);

        assertThat(restoredId)
                .as("restore возвращает ту же строку (тот же id, "
                        + "а не «восстановленную копию»)")
                .isEqualTo(original.getId());

        Integer rowsByEmail = jdbc.queryForObject(
                "select count(*) from users where email = ?",
                Integer.class, EMAIL);
        assertThat(rowsByEmail)
                .as("ровно одна строка с этим email (дубля нет)")
                .isEqualTo(1);

        Boolean deleted = jdbc.queryForObject(
                "select deleted from users where id = ?",
                Boolean.class, restoredId);
        assertThat(deleted)
                .as("после restore флаг deleted снят")
                .isFalse();
    }
}
