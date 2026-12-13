package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 22 (изоляция без транзакции): кошелёк с балансом.
 *
 * Сценарий: перевод между двумя кошельками — списание с одного и
 * зачисление на другой. Это две записи, и они должны выполняться
 * атомарно: либо обе, либо ни одной. Инфраструктурная сущность
 * кейса: решений в ней нет.
 */
@Entity
@Table(name = "case22_wallet")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Case22Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "case22_wallet_seq")
    @SequenceGenerator(name = "case22_wallet_seq", sequenceName = "case22_wallet_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 40)
    private String owner;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal balance = BigDecimal.ZERO;
}
