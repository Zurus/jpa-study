package com.example.jpalab.repository;

import com.example.jpalab.entity.StockMove;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Репозиторий темы 26: движения склада (SEQUENCE). */
public interface StockMoveRepository extends JpaRepository<StockMove, Long> {

    List<StockMove> findBySymbol(String symbol);
}
