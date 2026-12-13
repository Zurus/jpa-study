package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Case43Invoice;
import com.example.jpalab.entity.Case43InvoiceLine;
import com.example.jpalab.repository.Case43InvoiceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 43 (3/10): optimistic locking агрегата без
 * @Version.
 *
 * <p>Сценарий: агрегат «счёт» ({@code Case43Invoice} + строки
 * {@code Case43InvoiceLine}) меняется двумя «сторонами»: одна
 * загружает агрегат, другая в это время меняет строку счёта,
 * затем первая сохраняет свою УСТАРЕВШУЮ копию. Контракт
 * (тема 43: optimistic locking для агрегата): сохранение
 * устаревшей копии отклоняется версионным конфликтом, чужое
 * изменение не затирается (no lost update). Сейчас у агрегата
 * нет версионных полей — устаревшая копия молча затирает.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/entity/Case43Invoice.java}
 * и/или {@code Case43InvoiceLine.java}) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE43Test {

    private static final String NUMBER = "T45-43-INVOICE";

    @Autowired
    private Case43InvoiceRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case43_invoice_lines where invoice_id in (select id from case43_invoices where number = ?)", NUMBER);
        jdbc.update("delete from case43_invoices where number = ?", NUMBER);
    }

    @Test
    void staleInvoiceSaveIsRejectedByVersion() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        Long id = tx.execute(status -> {
            Case43Invoice invoice = new Case43Invoice(NUMBER);
            invoice.getLines().add(new Case43InvoiceLine(invoice, "T45-43-SKU", new BigDecimal("100.00")));
            return repository.save(invoice).getId();
        });

        // «Первая сторона» держит загруженную копию агрегата
        // (прочитала строку счёта — коллекция инициализирована).
        Case43Invoice stale = tx.execute(status -> {
            Case43Invoice invoice = repository.findById(id).orElseThrow();
            invoice.getLines().get(0).getAmount();
            return invoice;
        });

        // «Вторая сторона» в своей транзакции меняет строку счёта.
        tx.executeWithoutResult(status -> {
            Case43Invoice current = repository.findById(id).orElseThrow();
            current.getLines().get(0).setAmount(new BigDecimal("200.00"));
        });

        // «Первая сторона» сохраняет устаревшую копию.
        assertThatThrownBy(() -> tx.execute(status -> repository.save(stale)))
                .as("сохранение устаревшей копии агрегата отклоняется версионным конфликтом")
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);

        // Чужое изменение не затёрто (no lost update).
        BigDecimal amount = jdbc.queryForObject(
                "select l.amount from case43_invoice_lines l join case43_invoices i on l.invoice_id = i.id "
                        + "where i.number = ?",
                BigDecimal.class, NUMBER);
        assertThat(amount)
                .as("изменение второй стороны сохранено (lost update не произошло)")
                .isEqualByComparingTo("200.00");
    }
}
