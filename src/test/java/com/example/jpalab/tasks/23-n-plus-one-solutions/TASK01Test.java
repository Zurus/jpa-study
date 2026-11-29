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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 01. Обнаружение N+1 на @OneToMany: список Category
 * и обращение к LAZY-коллекции products.
 *
 * Данные: 4 категории (2, 1, 1 и 0 товаров). Наивная загрузка
 * (findAll + цикл по getProducts()) даёт 1 + N = 5 prepared statements:
 * один SELECT по категориям и по одному SELECT на каждую LAZY-коллекцию —
 * ВКЛЮЧАЯ пустую (коллекция с 0 элементов всё равно стоит запрос).
 *
 * ВАШ метод: `Map<String, List<String>> categoryProductsReport()` в
 * `ProductService` (наименование категории -> отсортированные имена товаров,
 * пустая коллекция -> пустой список). Реализуйте наивно: findAll() + цикл —
 * без JOIN FETCH и без @EntityGraph (это задание об обнаружении, а не
 * лечении). До реализации метод не найден и тест красный.
 */
@DataJpaTest
@Import(ProductService.class)
class TASK01Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductService productService;

    @PersistenceContext
    private EntityManager em;

    private void seed(String prefix, int[] sizes) {
        for (int i = 0; i < sizes.length; i++) {
            Category category = categoryRepository.save(
                    Category.builder().name(prefix + " A" + i).build());
            for (int j = 0; j < sizes[i]; j++) {
                productRepository.save(Product.builder()
                        .name(prefix + " A" + i + " P" + j)
                        .price(BigDecimal.valueOf(10 + j, 2))
                        .stockQuantity(1)
                        .category(category)
                        .build());
            }
        }
        em.flush();
        em.clear();
    }

    @Test
    void measureOneToManyNPlus1OnCategories() {
        seed("S A", new int[]{2, 1, 1, 0});

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();

        Map<String, List<String>> report = TaskTestSupport.invoke(productService,
                "categoryProductsReport", new Class<?>[]{});

        // содержимое отчёта: все 4 категории, у пустой — пустой список
        assertThat(report).hasSize(4);
        assertThat(report.get("S A A0")).containsExactly("S A A0 P0", "S A A0 P1");
        assertThat(report.get("S A A1")).containsExactly("S A A1 P0");
        assertThat(report.get("S A A2")).containsExactly("S A A2 P0");
        assertThat(report.get("S A A3")).isEmpty();

        // 1 SELECT по категориям + 4 SELECT по LAZY-коллекциям (1 + N)
        assertThat(statistics.getPrepareStatementCount())
                .as("наивная загрузка: 1 + 4 = 5 prepared statements")
                .isEqualTo(5);
    }
}
