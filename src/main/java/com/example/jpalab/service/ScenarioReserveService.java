package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioReserveRepository;
import org.springframework.stereotype.Service;

/**
 * Тема 45, кейс 20: резервирование остатка товара.
 *
 * Сценарий: два заказа могут резервировать один и тот же товар
 * одновременно. Логика «прочитать остаток под блокировкой, решить,
 * списать» должна выполняться как единое неделимое действие: пока
 * один резерв работает, второй ждёт и видит уже списанный остаток.
 */
@Service("scenarioReserveService")
public class ScenarioReserveService {

    private final ScenarioReserveRepository scenarioReserveRepository;

    public ScenarioReserveService(ScenarioReserveRepository scenarioReserveRepository) {
        this.scenarioReserveRepository = scenarioReserveRepository;
    }

    /**
     * Резервирует {@code quantity} штук товара с именем {@code name}.
     *
     * @return true, если остатка хватило и списание выполнено;
     *         false, если остатка не хватило
     */
    public boolean reserveStock(String name, int quantity) {
        Product product = scenarioReserveRepository.findByName(name)
                .orElseThrow(() -> new IllegalStateException("нет товара: " + name));

        if (product.getStockQuantity() < quantity) {
            return false;
        }

        // «медленный расчёт» скидок/накладных перед списанием
        try {
            Thread.sleep(150);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        product.setStockQuantity(product.getStockQuantity() - quantity);
        scenarioReserveRepository.save(product);
        return true;
    }
}
