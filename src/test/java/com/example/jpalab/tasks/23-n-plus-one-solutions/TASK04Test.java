package com.example.jpalab.tasks.t23;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ProductService;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 04. Сравнение: JOIN FETCH против @EntityGraph
 * (для @OneToMany).
 *
 * Данные: 3 категории "S D A" (2 товара), "S D B" (1), "S D C" (0).
 * Четыре фазы, в каждой — сброс persistence context и статистики:
 *  A: наивный цикл (тест сам) — 1 + 3 = 4;
 *  B: ВАШ метод из задания 02 `CategoryRepository.findAllWithProductsJoined()`
 *     — 1 запрос;
 *  C: ВАШ метод из задания 03 `CategoryRepository.findByNameStartingWith("")`
 *     (пустой префикс = все категории) — 1 запрос;
 *  D: ВАШ метод `ProductService.categoryLoadingComparison()` — сравнивает
 *     два способа и возвращает record
 *     `com.example.jpalab.dto.CategoryFetchComparison`
 *     (List&lt;String&gt; fetchJoinPairs, List&lt;String&gt; entityGraphPairs),
 *     где пары вида "имяКатегории::имяТовара", отсортированные.
 *     Обе пары списков обязаны совпасть между собой (данные одинаковые),
 *     а сам метод — сделать ровно 2 запроса (по одному на каждый способ).
 */
@DataJpaTest
@Import(ProductService.class)
class TASK04Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductService productService;

    @PersistenceContext
    private EntityManager em;

    @Test
    void compareJoinFetchAndEntityGraph() {
        Category a = categoryRepository.save(Category.builder().name("S D A").build());
        Category b = categoryRepository.save(Category.builder().name("S D B").build());
        categoryRepository.save(Category.builder().name("S D C").build()); // пустая
        productRepository.save(Product.builder().name("S D A P0")
                .price(BigDecimal.TEN).stockQuantity(1).category(a).build());
        productRepository.save(Product.builder().name("S D A P1")
                .price(BigDecimal.valueOf(11)).stockQuantity(1).category(a).build());
        productRepository.save(Product.builder().name("S D B P0")
                .price(BigDecimal.valueOf(12)).stockQuantity(1).category(b).build());
        em.flush();
        em.clear();

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();

        // Фаза A: наивный сценарий — 1 + 3 = 4
        statistics.clear();
        for (Category category : categoryRepository.findAll()) {
            category.getProducts().size();
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("наивный сценарий: 1 + 3 = 4")
                .isEqualTo(4);

        // Фаза B: JOIN FETCH — 1 запрос, все 3 категории
        em.clear();
        statistics.clear();
        List<Category> joined = TaskTestSupport.invoke(categoryRepository,
                "findAllWithProductsJoined", new Class<?>[]{});
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
        assertThat(joined).extracting(Category::getName)
                .containsExactlyInAnyOrder("S D A", "S D B", "S D C");

        // Фаза C: @EntityGraph (пустой префикс = все) — 1 запрос, все 3 категории
        em.clear();
        statistics.clear();
        List<Category> graphed = TaskTestSupport.invoke(categoryRepository,
                "findByNameStartingWith", new Class<?>[]{String.class}, "");
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
        assertThat(graphed).extracting(Category::getName)
                .containsExactlyInAnyOrder("S D A", "S D B", "S D C");

        // Фаза D: сравнение в сервисе — 2 запроса, одинаковые данные
        em.clear();
        statistics.clear();
        Object comparison = TaskTestSupport.invoke(productService,
                "categoryLoadingComparison", new Class<?>[]{});

        List<String> fetchJoinPairs;
        List<String> entityGraphPairs;
        try {
            fetchJoinPairs = (List<String>) comparison.getClass()
                    .getMethod("fetchJoinPairs").invoke(comparison);
            entityGraphPairs = (List<String>) comparison.getClass()
                    .getMethod("entityGraphPairs").invoke(comparison);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Задание не реализовано: categoryLoadingComparison() "
                    + "должна возвращать record com.example.jpalab.dto.CategoryFetchComparison "
                    + "с компонентами fetchJoinPairs и entityGraphPairs (List<String>).", e);
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("сравнение: по одному запросу на каждый способ")
                .isEqualTo(2);
        List<String> expected = List.of("S D A::S D A P0", "S D A::S D A P1", "S D B::S D B P0");
        assertThat(fetchJoinPairs).containsExactlyElementsOf(expected);
        assertThat(entityGraphPairs).containsExactlyElementsOf(expected);
    }
}
