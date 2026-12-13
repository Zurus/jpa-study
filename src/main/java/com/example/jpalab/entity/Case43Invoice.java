package com.example.jpalab.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Тема 45, кейс 43: корень агрегата счёта (инвойса) с элементами.
 *
 * <p>Сценарий: две «стороны» могут менять счёт одновременно:
 * один поток редактирует строки счёта, другой держит загруженную
 * ранее копию агрегата. Контракт: сохранение УСТАРЕВШЕЙ копии
 * обязано отклоняться версионным конфликтом (тема 43: optimistic
 * locking для агрегата), а не затирать чужие изменения
 * (lost update). Сейчас у агрегата нет версионных полей.</p>
 */
@Entity
@Table(name = "case43_invoices")
@Getter
@Setter
@NoArgsConstructor
public class Case43Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String number;

        @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Case43InvoiceLine> lines = new ArrayList<>();

    public Case43Invoice(String number) {
        this.number = number;
    }
}
