package com.jpalabbugs.c47;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Тема 45, кейс 47: запись аудита платёжного шлюза.
 *
 * <p>Статус платежа меняется (PENDING -> SETTLED) реальным
 * UPDATE; auditing обязан заполнить {@code updated_at}.
 * {@code @Version} у записи есть (версия после UPDATE = 1).
 * Модуль «платёжный шлюз» живёт в {@code com.jpalabbugs.c47}, и
 * всё, что ему нужно, должно быть объявлено в его конфигурации
 * ({@link Case47Config}) — контекст кейса собирается БЕЗ
 * основного класса приложения.</p>
 */
@Entity
@Table(name = "case47_audit_entry")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
public class Case47AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String code;

    @Version
    private Long version;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Case47AuditEntry(String code) {
        this.code = code;
    }
}
