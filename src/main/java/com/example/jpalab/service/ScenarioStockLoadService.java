package com.example.jpalab.service;

import com.example.jpalab.entity.StockMove;
import com.example.jpalab.repository.StockMoveRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 26: массовая выгрузка движений должна идти батчами.
 *
 * Сценарий: метод загружает в БД n движений по складу ({@code StockMove}
 * с SEQUENCE-идентификатором, который как раз позволяет Hibernate
 * откладывать INSERT и объединять их в JDBC-батчи, если включён
 * {@code hibernate.jdbc.batch_size}).
 *
 * Сейчас в цикле после каждой записи вызывается явный {@code em.flush()}
 * — каждый INSERT выполняется отдельным SQL-выражением, и батч никогда
 * не набирается. Исправь так, чтобы все вставки ушли одним батчем
 * (без flush в цикле), сохранив число записанных строк.
 */
@Service
public class ScenarioStockLoadService {

    private final StockMoveRepository moveRepository;

    @PersistenceContext
    private EntityManager em;

    public ScenarioStockLoadService(StockMoveRepository moveRepository) {
        this.moveRepository = moveRepository;
    }

    @Transactional
    public int loadStockMoves(String symbol, int n) {
        for (int i = 0; i < n; i++) {
            moveRepository.save(StockMove.of(symbol, i));
            em.flush(); // каждый INSERT уходит в БД отдельным SQL-выражением
        }
        return n;
    }
}
