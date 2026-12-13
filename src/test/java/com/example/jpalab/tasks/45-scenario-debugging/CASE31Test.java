package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c31.Report31;
import com.jpalabbugs.c31.Section31;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 31 (1/10): orphanRemoval vs cascade = REMOVE.
 *
 * Сценарий: отчёт состоит из секций. Контракт предметной области:
 * секция, вынутая из коллекции управляемого отчёта, должна удаляться
 * из БД как «сирота» (orphan removal) БЕЗ явного {@code em.remove}.
 * Сейчас маппинг коллекции — {@code cascade = REMOVE} без
 * orphanRemoval: вынутая секция не удаляется, в таблице остаётся
 * «осиротевшая» строка.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущности кейса
 * ({@code com.jpalabbugs.c31.Report31}, {@code com.jpalabbugs.c31.Section31})
 * и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге
 * (src/main/java/com/jpalabbugs/c31/Report31.java) и исправь его.
 * Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c31")
class CASE31Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void orphanedSectionIsDeletedOnCollectionRemove() {
        // «Первый запрос»: создание отчёта и двух секций.
        Report31 report = new Report31("T45-31-R1");
        Section31 section1 = new Section31("S1");
        Section31 section2 = new Section31("S2");
        section1.setReport(report);
        section2.setReport(report);
        report.getSections().add(section1);
        report.getSections().add(section2);
        em.persist(report);
        em.persist(section1);
        em.persist(section2);
        em.flush();
        em.clear();

        // «Второй запрос»: секцию вынимают из коллекции управляемого отчёта.
        Report31 managedReport = em.find(Report31.class, report.getId());
        Section31 managedSection1 = em.find(Section31.class, section1.getId());
        assertThat(managedReport).as("отчёт загружен").isNotNull();
        managedReport.getSections().remove(managedSection1);
        em.flush();

        Long sectionsInDb = (Long) em.createNativeQuery(
                        "select count(*) from case31_section where report_id = :id")
                .setParameter("id", report.getId())
                .getSingleResult();
        assertThat(sectionsInDb)
                .as("вынутая из коллекции секция — «сирота» и должна быть удалена из БД")
                .isEqualTo(1);

        Long reportsInDb = (Long) em.createNativeQuery(
                        "select count(*) from case31_report where id = :id")
                .setParameter("id", report.getId())
                .getSingleResult();
        assertThat(reportsInDb)
                .as("сам отчёт при этом остаётся в БД")
                .isEqualTo(1);
    }
}
