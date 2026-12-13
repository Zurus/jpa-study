package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c16.Note;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Тема 45, кейс 16 (6/10): @Converter с null.
 *
 * Сценарий: служебная заметка ({@code Note}) хранит текст через
 * конвертер: в БД — верхний регистр, в приложении — нижний. Заметка
 * может не иметь текста (null) — такие строки легальны. Сейчас
 * сохранение заметки без текста роняет весь поток.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущность кейса
 * ({@code com.jpalabbugs.c16.Note}) и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в
 * src/main/java/com/jpalabbugs/c16/NoteTextConverter.java и исправь
 * его. Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c16")
class CASE16Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void noteWithNullTextIsPersistable() {
        em.persist(new Note("  hello "));
        em.persist(new Note(null));
        em.flush();

        List<String> texts = em.createNativeQuery(
                "select text from case16_note order by id")
                .getResultList();
        assertThat(texts)
                .as("в БД — верхний регистр; заметка без текста — NULL-строка")
                .containsExactly("HELLO", null);
    }
}
