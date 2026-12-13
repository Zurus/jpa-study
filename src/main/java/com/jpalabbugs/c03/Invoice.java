package com.jpalabbugs.c03;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 03: счёт.
 *
 * Счёт всегда выставлен конкретному клиенту. Справочник таблиц в
 * продакшене старее кода: колонка-ссылка на клиента в таблице
 * case03_invoice — customer_ref (имя зафиксировано в миграциях и
 * используется BI-отчётами).
 */
@Entity
@Table(name = "case03_invoice")
@Getter
@Setter
@NoArgsConstructor
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @ManyToOne
    private Customer customer;

    public Invoice(BigDecimal amount) {
        this.amount = amount;
    }
}
