package com.example.jpalab.service;

import com.example.jpalab.entity.Case32StockItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Тема 45, кейс 32: @Transactional — self-invocation.
 *
 * <p>Сценарий: выровнять остаток по списку позиций склада. Каждая
 * позиция должна обновляться в СВОЕЙ свежей транзакции, чтобы сбой
 * на одной позиции не катил остальные. {@code applyStockInOwnTransaction}
 * помечен {@code @Transactional}, но вызывается напрямую из метода
 * того же класса.</p>
 */
@Service("scenarioStockAdjustService")
public class ScenarioStockAdjustService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Устанавливает остаток {@code target} по каждой позиции списка.
     * Контракт: каждая позиция — в своей (свежей) транзакции.
     */
    public void adjustStocks(List<Long> ids, int target) {
        for (Long id : ids) {
            // «Своя транзакция на позицию» — но вызов идёт напрямую,
            // внутри того же класса.
            applyStockInOwnTransaction(id, target);
        }
    }

    @Transactional
    public void applyStockInOwnTransaction(Long id, int target) {
        Case32StockItem item = em.find(Case32StockItem.class, id);
        if (item == null) {
            throw new IllegalStateException("нет строки остатка: " + id);
        }
        item.setQuantity(target);
        em.flush();
    }
}
