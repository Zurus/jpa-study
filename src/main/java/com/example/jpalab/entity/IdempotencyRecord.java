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

/**
 * Тема 39 (Optimistic retry и идемпотентность): запись идемпотентности.
 *
 * <p>Колонка {@code op_key} имеет UNIQUE-ограничение: для одного
 * idempotency-ключа в таблице не может быть двух строк. Это делает
 * «check-then-act» безопасным при гонке двух «запросов» с одним ключом:
 * кто не успел зафиксировать ключ, тот столкнётся либо с версионным
 * конфликтом, либо с нарушением уникальности (задание 07).</p>
 *
 * <p>{@code result} хранит сериализованный результат операции, чтобы
 * повторный вызов с тем же ключом мог вернуть тот же результат,
 * не выполняя операцию заново (replay).</p>
 */
@Entity
@Table(name = "idempotency_records")
@Getter
@Setter
@NoArgsConstructor
public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "op_key", nullable = false, unique = true, length = 64)
    private String key;

    @Column(name = "result", length = 255)
    private String result;

    public IdempotencyRecord(String key, String result) {
        this.key = key;
        this.result = result;
    }
}
