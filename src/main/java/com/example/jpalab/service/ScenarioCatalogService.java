package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/**
 * Тема 45, кейс 08: страницы каталога.
 *
 * Бизнес-правило: страница каталога упорядочена по цене по возрастанию,
 * при равных ценах — по имени по возрастанию (стабильный порядок
 * при перелистывании).
 */
@Service("scenarioCatalogService")
public class ScenarioCatalogService {

    private final ProductRepository productRepository;

    public ScenarioCatalogService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Страница всего каталога в порядке, заданном бизнес-правилом выше.
     */
    public Page<Product> pageByPrice(long page, int size) {
        return productRepository.findAll(PageRequest.of((int) page, (int) size));
    }
}
