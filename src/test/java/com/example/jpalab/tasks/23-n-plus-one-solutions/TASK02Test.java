package com.example.jpalab.tasks.t23;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Hibernate;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 02. Лечение N+1 на @OneToMany через JOIN FETCH.
 *
 * Данные: 4 категории (2, 1, 1 и 0 товаров).
 * Фаза A (тест сам): наивный цикл — 1 + 4 = 5 prepared statements.
 * Фаза B (ВАШ метод): `List<Category> findAllWithProductsJoined()` в
 * `CategoryRepository` — ОДИН запрос на категории ВМЕСТЕ с коллекциями
 * products (левый fetch join — пустая категория обязана остаться в
 * результате), без дубликатов инстанции и без дополнительных запросов.
 */
@DataJpaTest
class TASK02Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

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
    void joinFetchEliminatesNPlus1OnOneToMany() {
        seed("S B", new int[]{2, 1, 1, 0});

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();

        // Фаза A: наивный сценарий — 1 + 4 = 5
        statistics.clear();
        List<Category> naive = categoryRepository.findAll();
        for (Category category : naive) {
            category.getProducts().size();
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("наивный сценарий: 1 + 4 = 5")
                .isEqualTo(5);

        // Фаза B: ВАШ метод — ровно 1 запрос
        em.clear();
        statistics.clear();
        List<Category> joined = TaskTestSupport.invoke(categoryRepository,
                "findAllWithProductsJoined", new Class<?>[]{});

        assertThat(statistics.getPrepareStatementCount())
                .as("JOIN FETCH: один запрос на категории с коллекциями")
                .isEqualTo(1);
        // все 4 категории, включая пустую (LEFT JOIN)
        assertThat(joined).extracting(Category::getName)
                .containsExactlyInAnyOrder("S B A0", "S B A1", "S B A2", "S B A3");
        // без дубликатов инстанции
        assertThat(joined.stream().map(System::identityHashCode).distinct().count())
                .isEqualTo(4);
        // коллекции уже загружены
        assertThat(joined).allSatisfy(c ->
                assertThat(Hibernate.isInitialized(c.getProducts())).isTrue());

        // доступ к коллекциям после загрузки — без доп. SQL
        statistics.clear();
        int total = joined.stream().mapToInt(c -> c.getProducts().size()).sum();
        assertThat(total).isEqualTo(4);
        assertThat(statistics.getPrepareStatementCount())
                .as("коллекции уже инициализированы fetch join'ом")
                .isZero();
    }
}
