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
 * Тема 38 (Soft delete и уникальные ограничения): пользователь.
 *
 * <p>Колонки {@code email} и {@code username} имеют UNIQUE-ограничения
 * на уровне БД (создаются из аннотаций при DDL). {@code email} —
 * nullable: альтернативная стратегия уникальности (задание 07) опирается
 * на то, что NULL-значения не конфликтуют между собой в
 * UNIQUE-колонке.</p>
 *
 * <p>В стартовом коде на сущности НЕТ {@code @SQLDelete}/{@code @Where}
 * (механика аннотаций — тема 27): soft delete здесь выполняется
 * явно, сервисом студента, как UPDATE флага {@code deleted}.</p>
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", unique = true)
    private String email;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "deleted", nullable = false)
    private boolean deleted;

    public User(String email, String username) {
        this.email = email;
        this.username = username;
    }
}
