package com.example.jpalab.entity.cascade;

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
 * Тема 31 (стартовый код): родитель с cascade = REMOVE и БЕЗ
 * orphanRemoval — вторая сторона сравнения темы.
 * Таблица {@code cascade_parents}: id, name.
 */
@Entity
@Table(name = "cascade_parents")
@Getter
@Setter
public class CascadeParent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.REMOVE)
    private List<CascadeChild> children = new ArrayList<>();

    public void addChild(CascadeChild child) {
        child.setParent(this);
        children.add(child);
    }
}
