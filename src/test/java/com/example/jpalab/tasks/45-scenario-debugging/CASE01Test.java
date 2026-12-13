package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c01.Feedback;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 01 (1/10): Entity без @Id.
 *
 * Сценарий: приложение принимает отзыв клиента и возвращает его id
 * заказчику. Интеграционный прогон падает: Hibernate не может сопоставить
 * сущность с таблицей — первичный ключ в маппинге не объявлен.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущность кейса
 * ({@code com.jpalabbugs.c01.Feedback}) и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге
 * (src/main/java/com/jpalabbugs/c01/Feedback.java) и исправь его.
 * Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c01")
class CASE01Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void feedbackIsSavedWithGeneratedId() {
        Feedback feedback = new Feedback("Сделайте дешевле");

        em.persist(feedback);
        em.flush();

        assertThat(feedback.getId())
                .as("у сохранённого отзыва назначен id")
                .isNotNull();

        Long rows = (Long) em.createNativeQuery(
                "select count(*) from case01_feedback where id = :id", Long.class)
                .setParameter("id", feedback.getId())
                .getSingleResult();
        assertThat(rows)
                .as("строка отзыва есть в БД")
                .isEqualTo(1L);
    }
}
