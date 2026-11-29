package com.example.jpalab.tasks.t23;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 09. DTO-проекция против N+1.
 *
 * Данные: 3 категории "S I A" (2 товара), "S I B" (1), "S I C" (0).
 * Задача: строки «категория + товар» без загрузки LAZY-коллекций.
 *
 * Фаза A (тест сам): наивный сценарий — 1 + 3 = 4.
 * Фаза B (ВАШИ артефакты):
 *  1) open interface projection `com.example.jpalab.dto.CategoryProductPair`
 *     с геттерами getCategoryName() и getProductName();
 *  2) `List<CategoryProductPair> findAllCategoryProductPairs()` в
 *     `CategoryRepository` — плоский запрос с left join коллекции
 *     (каждый товар категории — отдельная строка; у пустой категории —
 *     одна строка с null-товаром). Итог: 4 строки ОДНИМ запросом,
 *     LAZY-коллекции при этом не загружаются вообще.
 */
@DataJpaTest
class TASK09Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void dtoProjectionRemovesNPlus1() {
        Category a = categoryRepository.save(Category.builder().name("S I A").build());
        Category b = categoryRepository.save(Category.builder().name("S I B").build());
        categoryRepository.save(Category.builder().name("S I C").build()); // пустая
        productRepository.save(Product.builder().name("S I A P0")
                .price(BigDecimal.TEN).stockQuantity(1).category(a).build());
        productRepository.save(Product.builder().name("S I A P1")
                .price(BigDecimal.valueOf(11)).stockQuantity(1).category(a).build());
        productRepository.save(Product.builder().name("S I B P0")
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

        // Фаза B: ВАША проекция — ровно 1 запрос
        em.clear();
        statistics.clear();
        List<Object> rows = TaskTestSupport.invoke(categoryRepository,
                "findAllCategoryProductPairs", new Class<?>[]{});

        assertThat(statistics.getPrepareStatementCount())
                .as("плоская проекция: один запрос")
                .isEqualTo(1);
        // 2 + 1 + 1 (пустая категория -> строка с null-товаром) = 4 строки
        assertThat(rows).hasSize(4);

        List<List<String>> pairs = rows.stream().map(row -> {
            try {
                return Arrays.asList(
                        (String) row.getClass().getMethod("getCategoryName").invoke(row),
                        (String) row.getClass().getMethod("getProductName").invoke(row));
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("Задание не реализовано: элемент результата должен "
                        + "быть проекцией com.example.jpalab.dto.CategoryProductPair "
                        + "с геттерами getCategoryName() и getProductName().", e);
            }
        }).toList();
        assertThat(pairs).containsExactlyInAnyOrder(
                Arrays.asList("S I A", "S I A P0"),
                Arrays.asList("S I A", "S I A P1"),
                Arrays.asList("S I B", "S I B P0"),
                Arrays.asList("S I C", null));
    }
}
