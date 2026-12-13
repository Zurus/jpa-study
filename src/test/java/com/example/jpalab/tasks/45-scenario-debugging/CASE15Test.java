package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c15.Doc;
import com.jpalabbugs.c15.OdtDoc;
import com.jpalabbugs.c15.PdfDoc;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 15 (5/10): @Inheritance без @DiscriminatorColumn.
 *
 * Сценарий: иерархия документов (SINGLE_TABLE, таблица
 * {@code case15_doc}). Отчётная схема фиксирует колонку-дискриминатор
 * {@code doctype} со значениями {@code PDF} / {@code ODT} (BI читает её
 * напрямую). Сейчас Hibernate сам придумывает имя колонки-дискриминатора
 * и значения, и схема не совпадает с отчётной.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущности кейса
 * ({@code com.jpalabbugs.c15.Doc} + подклассы) и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге наследования
 * (src/main/java/com/jpalabbugs/c15/) и исправь его. Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c15")
class CASE15Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void singleTableHierarchyUsesFixedDiscriminatorColumn() {
        List<String> columns = em.createNativeQuery(
                "select column_name from information_schema.columns where table_name = 'CASE15_DOC'")
                .getResultList();
        assertThat(columns)
                .as("отчётная схема фиксирует колонку-дискриминатор doctype (факт: %s)", columns)
                .contains("DOCTYPE");

        em.persist(new PdfDoc("T45-15-PDF", 3));
        em.persist(new OdtDoc("T45-15-ODT", 5));
        em.flush();
        em.clear();

        List<Doc> docs = em.createQuery("select d from Doc d order by d.id", Doc.class)
                .getResultList();
        assertThat(docs)
                .as("полиморфный запрос по корню возвращает оба подкласса")
                .hasSize(2);
        assertThat(docs.get(0)).isInstanceOf(PdfDoc.class);
        assertThat(((PdfDoc) docs.get(0)).getPages()).isEqualTo(3);
        assertThat(docs.get(1)).isInstanceOf(OdtDoc.class);
        assertThat(((OdtDoc) docs.get(1)).getPages()).isEqualTo(5);

        String doctype = (String) em.createNativeQuery(
                "select doctype from case15_doc where id = ?")
                .setParameter(1, docs.get(0).getId())
                .getSingleResult();
        assertThat(doctype)
                .as("значение PDF в колонке-дискриминаторе (BI-контракт)")
                .isEqualTo("PDF");
    }
}
