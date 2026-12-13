package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c18.Ticket;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 18 (8/10): @ElementCollection без @CollectionTable.
 *
 * Сценарий: тикет техподдержки ({@code Ticket}) несёт метки
 * (элементная коллекция). По договору с BI метки лежат в таблице
 * {@code case18_label_values} (колонки: {@code ticket_id},
 * {@code label_value}). Сейчас Hibernate складывает метки в свою
 * «умолчательную» таблицу, и BI-таблица остаётся пустой: отчёт
 * «метки тикета» не находит строк.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущность кейса
 * ({@code com.jpalabbugs.c18.Ticket}) и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге коллекции
 * (src/main/java/com/jpalabbugs/c18/Ticket.java) и исправь его.
 * Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c18")
class CASE18Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void labelsGoToContractualTable() {
        Ticket ticket = new Ticket("T45-18-T1", new LinkedHashSet<>(List.of("RED", "BLUE")));
        em.persist(ticket);
        em.flush();

        List<String> labels = em.createNativeQuery(
                "select label_value from case18_label_values where ticket_id = ?")
                .setParameter(1, ticket.getId())
                .getResultList();

        assertThat(labels)
                .as("метки тикета в BI-таблице case18_label_values")
                .containsExactlyInAnyOrder("RED", "BLUE");
    }
}
