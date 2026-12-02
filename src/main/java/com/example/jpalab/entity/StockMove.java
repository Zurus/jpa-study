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
import org.hibernate.annotations.BatchSize;

/**
 * Тема 26 (JDBC batching): «движение по складу» с SEQUENCE-идентификатором.
 *
 * SEQUENCE-идентификатор позволяет Hibernate откладывать INSERT до flush
 * и объединять их в JDBC-батчи (если включено hibernate.jdbc.batch_size).
 * {@code @BatchSize(size = 10)} задаёт размер батча именно для этой сущности.
 *
 * Инфраструктурная сущность: используется тестами темы 26,
 * решений заданий в ней нет.
 */
@Entity
@Table(name = "stock_moves")
@BatchSize(size = 10)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockMove {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "stock_move_seq")
    @SequenceGenerator(name = "stock_move_seq", sequenceName = "stock_move_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 8)
    private String symbol;

    @Column(nullable = false)
    private int delta;

    /** Фабрика для тестов: новое движение. */
    public static StockMove of(String symbol, int delta) {
        StockMove m = new StockMove();
        m.setSymbol(symbol);
        m.setDelta(delta);
        return m;
    }
}
