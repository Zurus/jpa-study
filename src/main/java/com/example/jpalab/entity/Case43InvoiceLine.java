package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 43: строка счёта — «лист» агрегата.
 *
 * <p>Версионный конфликт обязан срабатывать при изменении
 * СТРОКИ счёта из устаревшей копии: для этого версионные поля
 * нужны и у корня, и у строк (тема 43: версия только у корня
 * не защищает обновления строк — UPDATE строки не трогает
 * строку корня).</p>
 */
@Entity
@Table(name = "case43_invoice_lines")
@Getter
@Setter
@NoArgsConstructor
public class Case43InvoiceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id")
    private Case43Invoice invoice;

    @Column(nullable = false)
    private String sku;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

        public Case43InvoiceLine(Case43Invoice invoice, String sku, BigDecimal amount) {
        this.invoice = invoice;
        this.sku = sku;
        this.amount = amount;
    }
}
