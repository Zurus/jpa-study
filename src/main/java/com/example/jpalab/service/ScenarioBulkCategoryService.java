package com.example.jpalab.service;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Тема 45, кейс 51: «чистка» категории — удалить все её товары,
 * саму категорию оставить.
 *
 * <p>Товар может иметь элементы {@code product_items} (связь
 * {@code Product.items} с cascade = ALL + orphanRemoval): при
 * правильном удалении вместе с товаром уходят и его элементы.</p>
 */
@Service("scenarioBulkCategoryService")
public class ScenarioBulkCategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public ScenarioBulkCategoryService(CategoryRepository categoryRepository,
                                       ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    /**
     * Удаляет все товары категории (категория остаётся в БД).
     *
     * @return число удалённых товаров
     */
    @Transactional
    public int deleteProductsOfCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalStateException("нет категории: " + categoryId));
        List<Product> products = productRepository.findByCategory(category);
        // Баг: bulk-DELETE не проходит через JPA: cascade /
        // orphanRemoval не срабатывают, дочерние строки
        // (product_items и служебные таблицы) не удаляются —
        // внешний ключ product_items.product_id нарушается.
        productRepository.deleteAllInBatch(products);
        return products.size();
    }
}
