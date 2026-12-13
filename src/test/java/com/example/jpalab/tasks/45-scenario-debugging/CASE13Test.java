package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioSpecFilterService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 13 (3/10): Specification с null-фильтром.
 *
 * Сценарий: динамический фильтр каталога
 * ({@code ScenarioSpecFilterService.filter}). Контракт: аргумент null
 * означает «не фильтровать по этому признаку». Сейчас фильтр по
 * категории с null-аргументом возвращает пустой список вместо всего
 * каталога.
 *
 * До исправления тест красный. Найди баг в
 * src/main/java/com/example/jpalab/service/ScenarioSpecFilterService.java
 * и исправь его. Тест менять нельзя.
 */
@DataJpaTest
@Import(ScenarioSpecFilterService.class)
class CASE13Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ScenarioSpecFilterService filterService;

    @Test
    void nullArgumentMeansNoFilter() {
        Category category = categoryRepository.save(
                Category.builder().name("T45-13-ALPHA").build());
        productRepository.save(Product.builder()
                .name("T45-13-IN1")
                .price(new BigDecimal("10.00"))
                .stockQuantity(1)
                .category(category)
                .build());
        productRepository.save(Product.builder()
                .name("T45-13-ORPHAN")
                .price(new BigDecimal("20.00"))
                .stockQuantity(1)
                .build());

        List<Product> all = filterService.filter(null, null);
        assertThat(all)
                .extracting(Product::getName)
                .as("filter(null, null) = весь каталог (включая товар без категории)")
                .containsExactlyInAnyOrder("T45-13-IN1", "T45-13-ORPHAN");

        List<Product> withoutCategoryFilter = filterService.filter("T45-13-%", null);
        assertThat(withoutCategoryFilter)
                .as("null-категория = без фильтра по категории")
                .hasSize(2);

        List<Product> inCategory = filterService.filter(null, "T45-13-ALPHA");
        assertThat(inCategory)
                .extracting(Product::getName)
                .as("фильтр по категории работает")
                .containsExactly("T45-13-IN1");
    }
}
