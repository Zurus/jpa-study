package com.example.jpalab.tasks.t45;

import com.example.jpalab.service.ScenarioSlotClaimService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 49 (9/10): индекс без фильтра.
 *
 * <p>Сценарий: слот фиксируется «прозрачно»: повторная
 * фиксация снимает активную (строка остаётся в истории с
 * флагом active=false) и создаёт новую активную (тема 38:
 * уникальность «среди активных»). Контракт: по ключу может
 * быть не более ОДНОЙ АКТИВНОЙ фиксации, неактивные строки
 * (история) её НЕ блокируют, и ключ можно занять заново.
 * Сейчас UNIQUE-индекс по {@code claim_key} не имеет фильтра —
 * он покрывает все физические строки, включая неактивные,
 * и повторная фиксация падает нарушением уникальности.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/entity/Case49SlotClaim.java}
 * и/или {@code src/main/java/com/example/jpalab/service/
 * ScenarioSlotClaimService.java}) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE49Test {

    private static final String KEY = "T45-49-SLOT";

    @Autowired
    private ScenarioSlotClaimService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case49_slot_claims where claim_key = ? or claim_key is null", KEY);
    }

    @Test
    void renewalFreesClaimKey() {
        Long first = service.claim(KEY);
        // Повторная фиксация (обновление): активная снимается,
        // создаётся новая.
        Long second = service.claim(KEY);

        assertThat(second)
                .as("повторная фиксация создаёт новую запись (история сохраняется)")
                .isNotEqualTo(first);

        Integer activeCount = jdbc.queryForObject(
                "select count(*) from case49_slot_claims where claim_key = ? and active = true",
                Integer.class, KEY);
        assertThat(activeCount)
                .as("активных фиксаций по ключу ровно одна")
                .isEqualTo(1);

        Boolean firstActive = jdbc.queryForObject(
                "select active from case49_slot_claims where id = ?",
                Boolean.class, first);
        assertThat(firstActive)
                .as("старая фиксация сохранена в истории как неактивная")
                .isFalse();

        // Ключ освобождён: слот можно занять заново.
        Long third = service.claim(KEY);
        assertThat(third)
                .as("после обновления ключ можно занять третьей фиксацией")
                .isNotEqualTo(second);
    }
}
