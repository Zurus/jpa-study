package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c27.Case27Document;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 27 (7/10): soft delete без @Where.
 *
 * Сценарий: документы удаляются «логически» — флагом {@code deleted}.
 * Контракт: удалённые документы (deleted = true) невидимы для обычных
 * JPQL-запросов и {@code em.find} — их должен отфильтровать маппинг
 * уровня сущности (Hibernate {@code @Where}), а не каждая команда.
 *
 * Сейчас фильтрации нет: JPQL-запрос возвращает и «удалённые» документы
 * вместе с активными.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущность кейса
 * ({@code com.jpalabbugs.c27.Case27Document}) и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге
 * (src/main/java/com/jpalabbugs/c27/Case27Document.java) и исправь его.
 * Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c27")
class CASE27Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void softDeletedRowsAreHiddenFromQueries() {
        em.persist(new Case27Document("T45-27-ACTIVE", false));
        em.persist(new Case27Document("T45-27-DELETED", true));
        em.flush();

        // Обе строки физически есть в таблице (native-запрос не знает о @Where).
        long totalInDb = ((Number) em.createNativeQuery(
                "select count(*) from case27_document").getSingleResult()).longValue();
        assertThat(totalInDb)
                .as("обе строки (активная и «удалённая») физически хранятся в таблице")
                .isEqualTo(2);

        // Но JPQL должен вернуть только активную.
        List<Case27Document> docs = em.createQuery(
                "select d from Case27Document d order by d.name").getResultList();
        assertThat(docs)
                .as("JPQL-запрос видит только активные документы: логически удалённые "
                        + "фильтрует маппинг сущности (@Where)")
                .extracting(Case27Document::getName)
                .containsExactly("T45-27-ACTIVE");
    }
}
