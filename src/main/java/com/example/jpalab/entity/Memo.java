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
 * Тема 27 (Soft delete): «заметка» — сущность с колонкой {@code deleted},
 * но пока БЕЗ soft-delete аннотаций: {@code em.remove} выполняет
 * физический DELETE строки.
 *
 * Задание 01 темы: добавить на сущность {@code @SQLDelete} и {@code @Where}
 * (см. tasks/27-soft-delete/TASK-01.md) — тогда «удаление» станет
 * логическим UPDATE, а все загрузки JPA будут фильтровать
 * удалённые записи.
 *
 * Инфраструктурная сущность: решений заданий в ней нет.
 */
@Entity
@Table(name = "memos")
@Getter
@Setter
@NoArgsConstructor
public class Memo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String title;

    @Column(length = 500)
    private String body;

    @Column(nullable = false)
    private boolean deleted = false;

    /** Конструктор для тестов и сервисов: новая активная заметка. */
    public Memo(String title, String body) {
        this.title = title;
        this.body = body;
    }
}
