package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioStockReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 40: резервирование остатка без блокировки.
 *
 * <p>Сценарий: два заказа могут одновременно резервировать один и
 * тот же товар. Логика «прочитать остаток → решить → списать»
 * должна работать как неделимое целое: при нехватке остатка
 * резерв просто отклоняется (false), а не «проваливается»
 * версионным конфликтом, и перерасхода быть не может.</p>
 */
@Service("scenarioStockReservationService")
public class ScenarioStockReservationService {

    private final ScenarioStockReservationRepository repository;

    public ScenarioStockReservationService(ScenarioStockReservationRepository repository) {
        this.repository = repository;
    }

    /**
     * Резервирует {@code quantity} штук товара с именем {@code name}.
     *
     * @return true, если остатка хватило и списание выполнено;
     *         false, если остатка не хватило
     */
    @Transactional
    public boolean reserveStock(String name, int quantity) {
        Product product = repository.findByName(name)
                .orElseThrow(() -> new IllegalStateException("нет товара: " + name));

        if (product.getStockQuantity() < quantity) {
            return false;
        }

        // «Медленный расчёт» скидок/накладных перед списанием.
        try {
            Thread.sleep(250);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        product.setStockQuantity(product.getStockQuantity() - quantity);
        repository.save(product);
        return true;
    }
}
