package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

/**
 * Тема 26 (JDBC batching): вариант {@link StockMove} с IDENTITY-идентификатором.
 *
 * IDENTITY вынуждает Hibernate выполнять каждый INSERT немедленно
 * (чтобы сразу получить сгенерированный id), поэтому JDBC-батчинг
 * для таких вставок невозможен — даже при @BatchSize и batch_size &gt; 0.
 *
 * Инфраструктурная сущность: используется тестами темы 26,
 * решений заданий в ней нет.
 */
@Entity
@Table(name = "stock_moves_identity")
@BatchSize(size = 10)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockMoveIdentity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 8)
    private String symbol;

    @Column(nullable = false)
    private int delta;

    /** Фабрика для тестов: новое движение. */
    public static StockMoveIdentity of(String symbol, int delta) {
        StockMoveIdentity m = new StockMoveIdentity();
        m.setSymbol(symbol);
        m.setDelta(delta);
        return m;
    }
}
