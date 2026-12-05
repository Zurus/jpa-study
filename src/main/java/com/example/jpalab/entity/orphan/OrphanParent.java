package com.example.jpalab.entity.orphan;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Тема 31 (стартовый код): родитель с orphanRemoval = true и БЕЗ
 * cascade = REMOVE — одна сторона сравнения темы.
 * Таблица {@code orphan_parents}: id, name.
 */
@Entity
@Table(name = "orphan_parents")
@Getter
@Setter
public class OrphanParent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    /**
     * orphanRemoval = true + явный PERSIST/MERGE, БЕЗ cascade = REMOVE.
     * Факт стека (Hibernate 6.4): сам по себе orphanRemoval PERSIST/MERGE
     * НЕ подразумевает — transient-дети не сохраняются без явного PERSIST.
     */
    @OneToMany(mappedBy = "parent", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
    private List<OrphanChild> children = new ArrayList<>();

    public void addChild(OrphanChild child) {
        child.setParent(this);
        children.add(child);
    }
}
