package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 05: смена цены на складе.
 *
 * Сценарий: складской менеджер меняет цену существующего товара. Явного
 * {@code save()} в коде нет — изменение управляемого товара должно
 * применяться JPA к концу работы (dirty checking).
 */
@Service("scenarioPricingService")
public class ScenarioPricingService {

    private final ProductRepository productRepository;

    public ScenarioPricingService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Меняет цену товара с указанным id. Явного сохранения в методе нет.
     */
    public void updatePrice(long id, BigDecimal newPrice) {
        Product product = productRepository.findById(id).orElseThrow();
        product.setPrice(newPrice);
    }
}
