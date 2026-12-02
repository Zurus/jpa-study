package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 26 (JDBC batching): «заметка по складу» с SEQUENCE-идентификатором.
 *
 * Вторая SEQUENCE-сущность без связей с {@link StockMove}:
 * нужна для заданий про hibernate.order_inserts / order_updates
 * (порядок INSERT/UPDATE по таблицам stock_moves и stock_notes).
 *
 * Инфраструктурная сущность: используется тестами темы 26,
 * решений заданий в ней нет.
 */
@Entity
@Table(name = "stock_notes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockNote {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "stock_note_seq")
    @SequenceGenerator(name = "stock_note_seq", sequenceName = "stock_note_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 120)
    private String text;

    /** Фабрика для тестов: новая заметка. */
    public static StockNote of(String text) {
        StockNote n = new StockNote();
        n.setText(text);
        return n;
    }
}
