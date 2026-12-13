package com.jpalabbugs.c27;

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

/**
 * Тема 45, кейс 27 (soft delete): документ с флагом логического удаления.
 *
 * Контракт: «удалённые» документы (deleted = true) должны быть
 * невидимы для обычных JPQL-запросов и {@code em.find} — их должен
 * отфильтровать маппинг уровня сущности, а не каждая команда по
 * отдельности. Флаг хранится в колонке {@code deleted}.
 *
 * Тестовый контекст кейса поднимает ТОЛЬКО эту сущность и свою H2-базу.
 */
@Entity
@Table(name = "case27_document")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Case27Document {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "case27_doc_seq")
    @SequenceGenerator(name = "case27_doc_seq", sequenceName = "case27_doc_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 40)
    private String name;

    @Column(nullable = false)
    private boolean deleted;

    /** Фабрика для тестов: документ с флагом удаления. */
    public Case27Document(String name, boolean deleted) {
        this.name = name;
        this.deleted = deleted;
    }
}
