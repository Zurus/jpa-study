package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c14.Money;
import com.jpalabbugs.c14.Promo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 14 (4/10): @Embedded без @Embeddable.
 *
 * Сценарий: акция каталога ({@code Promo}) хранит цену во вложенном
 * (embedded) типе {@code Money}: две колонки в таблице
 * {@code case14_promo}. Сейчас сущность не может быть прочитана:
 * вложенный тип не объявлен как embeddable, и контекст кейса не
 * стартует.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущности кейса
 * ({@code com.jpalabbugs.c14.Promo}) и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге
 * (src/main/java/com/jpalabbugs/c14/) и исправь его. Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c14")
class CASE14Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void promoIsSavedWithEmbeddedPrice() {
        em.persist(new Promo("T45-14-SUMMER", new Money(new BigDecimal("100.00"), "USD")));
        em.flush();

        List<Object[]> rows = em.createNativeQuery(
                "select amount, currency from case14_promo where name = 'T45-14-SUMMER'")
                .getResultList();

        assertThat(rows)
                .as("строка акции с ценой из embedded-типа")
                .hasSize(1);
        assertThat(rows.get(0)[0])
                .as("колонка amount из embedded-типа")
                .isEqualTo(new BigDecimal("100.00"));
        assertThat(rows.get(0)[1])
                .as("колонка currency из embedded-типа")
                .isEqualTo("USD");
    }
}
