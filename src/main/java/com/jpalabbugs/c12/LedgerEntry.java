package com.jpalabbugs.c12;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedDate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Тема 45, кейс 12: проводка бухгалтерского реестра.
 *
 * Требования модуля: у каждой проводки есть {@code @Version} (оптимистичная
 * блокировка) и поле {@code updated_at}, которое ведёт auditing
 * (@LastModifiedDate): при каждом фактическом UPDATE колонка
 * {@code updated_at} должна заполняться автоматически.
 */
@Entity
@Table(name = "case12_ledger_entry")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Version
    private Long version;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public LedgerEntry(BigDecimal amount) {
        this.amount = amount;
    }
}
