package com.example.jpalab.tasks.t45;

import com.example.jpalab.dto.ProductReadModel;
import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ScenarioCatalogReadModelRepository;
import com.example.jpalab.service.ScenarioCatalogReadModelService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 46 (6/10): read model с LAZY-полем.
 *
 * <p>Сценарий: внешний потребитель получает «фотографии»
 * товаров — плоские read model ({@code ProductReadModel}).
 * Категория у товара — ленивое (LAZY) поле (тема 10:
 * fetch-стратегии): прочитать его можно только в рамках
 * открытой сессии. Контракт: read model строится внутри
 * транзакции, за её пределами —
 * {@code LazyInitializationException}. Сейчас сущности
 * загружаются одним (мгновенно завершающимся) вызовом, а
 * «фотография» снимается уже после его завершения.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/service/
 * ScenarioCatalogReadModelService.java}) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE46Test {

    private static final String PREFIX = "T45-46-";
    private static final String CATEGORY = "T45-46-CAT";

    @Autowired
    private ScenarioCatalogReadModelRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ScenarioCatalogReadModelService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like ?", PREFIX + "%");
        jdbc.update("delete from categories where name = ?", CATEGORY);
    }

    @Test
    void readModelIsBuiltWithoutLazyException() {
        Category category = categoryRepository.save(Category.builder().name(CATEGORY).build());
        productRepository.save(Product.builder()
                .name(PREFIX + "A")
                .price(new BigDecimal("10.00"))
                .stockQuantity(0)
                .category(category)
                .build());
        productRepository.save(Product.builder()
                .name(PREFIX + "B")
                .price(new BigDecimal("20.00"))
                .stockQuantity(0)
                .build());

        List<ProductReadModel> models = service.readModelsFor(PREFIX);

        assertThat(models)
                .as("read model для каждого товара; LAZY-поле прочитано внутри сессии")
                .hasSize(2);
        assertThat(models)
                .extracting(ProductReadModel::name, ProductReadModel::categoryName)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(PREFIX + "A", CATEGORY),
                        org.assertj.core.groups.Tuple.tuple(PREFIX + "B", null));
    }
}
