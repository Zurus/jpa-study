package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c02.Voucher;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 02 (2/10): неправильный @GeneratedValue.
 *
 * Сценарий: сервис выпускает ваучеры с сквозной нумерацией. Аудит
 * требует: первый выпущенный ваучер — номер 1, следующий — номер 2.
 * Фактически нумерация «перескакивает» — стратегия/параметры генерации
 * id выбраны неверно.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущность кейса
 * ({@code com.jpalabbugs.c02.Voucher}) и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в генерации id
 * (src/main/java/com/jpalabbugs/c02/Voucher.java) и исправь его.
 * Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c02")
class CASE02Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void voucherNumberingStartsFromOne() {
        Voucher first = new Voucher("V-0001");
        em.persist(first);
        em.flush();
        em.clear();

        Voucher second = new Voucher("V-0002");
        em.persist(second);
        em.flush();
        em.clear();

        Long firstId = (Long) em.createNativeQuery(
                "select id from case02_voucher where code = 'V-0001'", Long.class)
                .getSingleResult();
        Long secondId = (Long) em.createNativeQuery(
                "select id from case02_voucher where code = 'V-0002'", Long.class)
                .getSingleResult();

        assertThat(firstId)
                .as("первый выпущенный ваучер — номер 1")
                .isEqualTo(1L);
        assertThat(secondId)
                .as("второй выпущенный ваучер — номер 2")
                .isEqualTo(2L);
    }
}
