package com.example.jpalab.repository;

import com.example.jpalab.entity.StockMoveIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Репозиторий темы 26: движения склада (IDENTITY). */
public interface StockMoveIdentityRepository extends JpaRepository<StockMoveIdentity, Long> {

    List<StockMoveIdentity> findBySymbol(String symbol);
}
