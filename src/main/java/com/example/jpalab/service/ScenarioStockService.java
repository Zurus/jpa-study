package com.example.jpalab.service;

import com.example.jpalab.repository.ScenarioBulkRepository;
import org.springframework.stereotype.Service;

/**
 * Тема 45, кейс 09: массовая перестановка остатков партии.
 */
@Service("scenarioStockService")
public class ScenarioStockService {

    private final ScenarioBulkRepository scenarioBulkRepository;

    public ScenarioStockService(ScenarioBulkRepository scenarioBulkRepository) {
        this.scenarioBulkRepository = scenarioBulkRepository;
    }

    /**
     * Выставляет остаток у всей партии товаров с указанным префиксом имени.
     *
     * @return число затронутых строк
     */
    public int restockByPrefix(String prefix, int stock) {
        return scenarioBulkRepository.setStockByPrefix(prefix, stock);
    }
}
