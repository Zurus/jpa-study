package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 48: расчётный счёт.
 *
 * <p>Контракт: номер счёта — уникальное бизнес-значение
 * (тема 12/38: ограничения как последняя линия защиты
 * целостности). Сервис проверяет уникальность перед созданием,
 * но «параллельные» процессы (скрипты миграции, внешние
 * интеграции) пишут в таблицу напрямую — мимо сервиса. У
 * таблицы должна быть защита от дубля номера на уровне
 * БД, а не только в сервисе.</p>
 */
@Entity
@Table(name = "case48_accounts")
@Getter
@Setter
@NoArgsConstructor
public class Case48Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    public Case48Account(String accountNumber, BigDecimal balance) {
        this.accountNumber = accountNumber;
        this.balance = balance;
    }
}
