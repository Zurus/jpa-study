package com.example.jpalab.service;

import com.example.jpalab.repository.ScenarioBulkPriceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 60: пакетное обновление цен по категории.
 *
 * <p>Контракт: при смене цен у каждой изменённой строки должен
 * обновляться и аудиторский штамп {@code updated_at} (Auditing):
 * «когда цену поменяли» видно по каждой строке.</p>
 */
@Service("scenarioBulkPriceService")
public class ScenarioBulkPriceService {

    private final ScenarioBulkPriceRepository repository;

    public ScenarioBulkPriceService(ScenarioBulkPriceRepository repository) {
        this.repository = repository;
    }

    /**
     * Ставит новую цену всем товарам категории.
     *
     * @return число обновлённых строк
     */
    @Transactional
    public int updatePricesByCategory(String categoryName, BigDecimal newPrice) {
        // Баг: bulk-UPDATE (JPQL) не проходит через JPA-сущности:
        // слушатели auditing не срабатывают, updated_at всех
        // изменённых строк остаётся устаревшим (время вставки).
        return repository.bulkSetPrice(categoryName, newPrice);
    }
}
