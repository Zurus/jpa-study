package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.repository.ScenarioCategoryReportRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 07 (7/10): @Query с неправильным JPQL.
 *
 * Сценарий: отчёт «товары категории + товары без категории»
 * (реестр, где осиротевшие товары должны остаться на контроле).
 * Метод
 * {@code ScenarioCategoryReportRepository.findInCategoryOrOrphaned}
 * возвращает НЕВЕРНОЕ множество: товары без категории из результата
 * выпадают.
 *
 * До исправления тест красный. Найди баг в JPQL
 * (src/main/java/com/example/jpalab/repository/ScenarioCategoryReportRepository.java)
 * и исправь его. Тест менять нельзя.
 */
@DataJpaTest
class CASE07Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ScenarioCategoryReportRepository reportRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void reportContainsOrphanedProductsToo() {
        Category category = categoryRepository.save(
                Category.builder().name("T45-07-ALPHA").build());

        for (int i = 1; i <= 3; i++) {
            productRepository.save(Product.builder()
                    .name("T45-07-IN" + i)
                    .price(new BigDecimal("10.00"))
                    .stockQuantity(1)
                    .category(category)
                    .build());
        }
        for (int i = 1; i <= 2; i++) {
            productRepository.save(Product.builder()
                    .name("T45-07-ORPHAN" + i)
                    .price(new BigDecimal("20.00"))
                    .stockQuantity(1)
                    .build());
        }
        em.flush();
        em.clear();

        List<Product> rows = reportRepository.findInCategoryOrOrphaned("T45-07-ALPHA");

        assertThat(rows)
                .as("3 товара категории + 2 осиротевших товара")
                .hasSize(5);
        assertThat(rows)
                .extracting(Product::getName)
                .as("осиротевшие товары присутствуют в отчёте")
                .contains("T45-07-ORPHAN1", "T45-07-ORPHAN2");
    }
}
