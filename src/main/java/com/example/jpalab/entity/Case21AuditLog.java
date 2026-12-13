package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Тема 45, кейс 21 (REQUIRES_NEW): запись журнала аудита.
 *
 * Сценарий: сервис меняет остаток товара и пишет строку аудита.
 * Строка аудита должна фиксироваться в ОТДЕЛЬНОЙ (REQUIRES_NEW)
 * транзакции, чтобы она сохранилась даже если основная операция
 * откатится. Инфраструктурная сущность кейса: решений в ней нет.
 */
@Entity
@Table(name = "case21_audit_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Case21AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "case21_audit_seq")
    @SequenceGenerator(name = "case21_audit_seq", sequenceName = "case21_audit_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 48)
    private String subject;

    @Column(nullable = false)
    private int delta;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Case21AuditLog(String subject, int delta) {
        this.subject = subject;
        this.delta = delta;
        this.createdAt = LocalDateTime.now();
    }
}
