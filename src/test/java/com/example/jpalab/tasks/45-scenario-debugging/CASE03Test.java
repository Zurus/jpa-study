package com.example.jpalab.tasks.t45;

import com.jpalabbugs.c03.Customer;
import com.jpalabbugs.c03.Invoice;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 03 (3/10): @ManyToOne без @JoinColumn.
 *
 * Сценарий: сервис выставил клиенту счёт. В продакшене колонка-ссылка на
 * клиента в таблице {@code case03_invoice} — {@code customer_ref}: имя
 * зафиксировано в миграциях старее кода и используется BI-отчётами.
 * Hibernate сам подберёл имя FK-колонки, и приложение пишет внешнюю
 * ссылку не в ту колонку, что ожидает схема.
 *
 * Тестовый контекст поднимает ТОЛЬКО сущности кейса
 * ({@code com.jpalabbugs.c03.Customer}, {@code com.jpalabbugs.c03.Invoice})
 * и свою H2-базу.
 *
 * До исправления тест красный. Найди баг в маппинге
 * (src/main/java/com/jpalabbugs/c03/Invoice.java) и исправь его.
 * Тест менять нельзя.
 */
@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@EntityScan("com.jpalabbugs.c03")
class CASE03Test {

    @PersistenceContext
    private EntityManager em;

    @Test
    void invoiceReferencesCustomerByLegacyColumn() {
        Customer customer = new Customer("ООО Ромашка");
        em.persist(customer);

        Invoice invoice = new Invoice(new BigDecimal("100.00"));
        invoice.setCustomer(customer);
        em.persist(invoice);
        em.flush();

        List<String> invoiceColumns = em.createNativeQuery(
                "select column_name from information_schema.columns where table_name = 'CASE03_INVOICE'")
                .getResultList();
        assertThat(invoiceColumns)
                .as("в таблице case03_invoice есть колонка customer_ref")
                .contains("CUSTOMER_REF");

        Long invoiceId = (Long) em.createNativeQuery(
                "select id from case03_invoice where amount = 100.00", Long.class)
                .getSingleResult();
        Long fk = (Long) em.createNativeQuery(
                "select customer_ref from case03_invoice where id = :id", Long.class)
                .setParameter("id", invoiceId)
                .getSingleResult();
        assertThat(fk)
                .as("FK счёта на клиента записана в колонку customer_ref")
                .isNotNull();

        em.clear();
        Long fkAgain = (Long) em.createNativeQuery(
                "select i.customer_ref from case03_invoice i "
                        + "where i.customer_ref = (select c.id from case03_customer c "
                        + "where c.name = 'ООО Ромашка')", Long.class)
                .getSingleResult();
        assertThat(fkAgain)
                .as("счёт ссылается именно на сохранённого клиента")
                .isNotNull();
    }
}
