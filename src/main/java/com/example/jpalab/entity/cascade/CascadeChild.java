package com.example.jpalab.entity.cascade;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Тема 31 (стартовый код): ребёнок {@link CascadeParent}.
 * Таблица {@code cascade_children}: id, name, parent_id (FK).
 */
@Entity
@Table(name = "cascade_children")
@Getter
@Setter
public class CascadeChild {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private CascadeParent parent;
}
