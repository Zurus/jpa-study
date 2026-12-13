package com.jpalabbugs.c31;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Тема 45, кейс 31 (маппинг): отчёт с секциями.
 *
 * <p>Контракт предметной области: секция, вынутая из коллекции
 * управляемого отчёта, должна удаляться из БД как «сирота»
 * (orphan removal), без явного {@code em.remove}.
 * Маппинг коллекции — объект изучения кейса.</p>
 */
@Entity
@Table(name = "case31_report")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Report31 {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String name;

    @OneToMany(mappedBy = "report", cascade = CascadeType.REMOVE)
    private List<Section31> sections = new ArrayList<>();

    public Report31(String name) {
        this.name = name;
    }
}
