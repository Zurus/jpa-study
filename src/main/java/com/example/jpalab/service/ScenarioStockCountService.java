package com.example.jpalab.service;

import com.example.jpalab.entity.StockMove;
import com.example.jpalab.repository.StockMoveRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 25: flush перед запросом.
 *
 * Сценарий: {@code countMovesForSymbol} добавляет движение по складу
 * ({@code StockMove} с SEQUENCE-идентификатором — INSERT откладывается
 * до flush) и сразу считает число движений по этому символу. Результат
 * должен УЧИТЫВАТЬ только что добавленное движение.
 *
 * Для производительности здесь выключен автоматический flush
 * ({@code FlushModeType.COMMIT}: flush только в момент commit). Но перед
 * подсчётом flush явно не вызывается — SELECT читает таблицу до того, как
 * INSERT записан, и считает на одну строку меньше.
 *
 * Исправь так, чтобы запрос считал новое движение (flush перед запросом).
 */
@Service
public class ScenarioStockCountService {

    private final StockMoveRepository moveRepository;

    @PersistenceContext
    private EntityManager em;

    public ScenarioStockCountService(StockMoveRepository moveRepository) {
        this.moveRepository = moveRepository;
    }

    @Transactional
    public long countMovesForSymbol(String symbol, int newDelta) {
        StockMove move = StockMove.of(symbol, newDelta);

        em.setFlushMode(FlushModeType.COMMIT);
        moveRepository.save(move); // INSERT отложен: flush — только в момент commit

        // Подсчёт движений по символу: должен учитывать только что добавленное.
        Long count = ((Number) em.createNativeQuery(
                        "select count(*) from stock_moves where symbol = :symbol")
                .setParameter("symbol", symbol)
                .getSingleResult()).longValue();
        return count;
    }
}
