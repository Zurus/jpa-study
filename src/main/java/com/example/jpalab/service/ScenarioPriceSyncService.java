package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.exception.ScenarioSyncException;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Тема 45, кейс 19: пакетная синхронизация цен.
 *
 * Бизнес-контракт: партия атомарна — если хотя бы одно изменение в
 * партии не проходит валидацию (отрицательная цена), изменения НЕ
 * применяются вообще: транзакция откатывается целиком.
 */
@Service("scenarioPriceSyncService")
public class ScenarioPriceSyncService {

    private final ProductRepository productRepository;

    public ScenarioPriceSyncService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Применяет карту «id товара -> новая цена». Валидация выполняется
     * по ходу партии: первое невалидное значение бросает
     * {@link ScenarioSyncException}.
     */
    @Transactional
    public void syncPrices(Map<Long, BigDecimal> priceById) throws ScenarioSyncException {
        for (Map.Entry<Long, BigDecimal> entry : priceById.entrySet()) {
            Product product = productRepository.findById(entry.getKey()).orElseThrow();
            if (entry.getValue().signum() < 0) {
                throw new ScenarioSyncException(
                        "отрицательная цена для товара " + product.getId());
            }
            product.setPrice(entry.getValue());
        }
    }
}
