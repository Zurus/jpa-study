package com.example.jpalab.tasks.t23;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 05. N+1 на @ManyToOne: список Product и обращение
 * к LAZY-ассоциации category; лечение JOIN FETCH / @EntityGraph.
 *
 * Данные: 4 товара — три с РАЗНЫМИ категориями и один БЕЗ категории
 * (category = null). Товар с null-категорией — ловушка: внутренний
 * (INNER) fetch join потеряет его из результата. Правильный способ —
 * левый fetch join (или @EntityGraph: в Hibernate 6.4 to-one-граф
 * строятся как LEFT JOIN и null не теряется).
 *
 * Фаза A (тест сам): наивный цикл — 1 + 3 = 4 (null-категория запроса
 * не стоит).
 * Фаза B (ВАШ метод): `List<Product> findAllWithCategoryLoaded()` в
 * `ProductRepository` — ровно 1 запрос, все 4 товара (включая
 * null-категорию), категории уже загружены.
 */
@DataJpaTest
class TASK05Test {

    @Autowired
    private ProductRepository productRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void manyToOneNPlus1DetectionAndFix() {
        Category c1 = Category.builder().name("S E C1").build();
        Category c2 = Category.builder().name("S E C2").build();
        Category c3 = Category.builder().name("S E C3").build();
        em.persist(c1);
        em.persist(c2);
        em.persist(c3);
        em.persist(Product.builder().name("S E P1")
                .price(BigDecimal.TEN).stockQuantity(1).category(c1).build());
        em.persist(Product.builder().name("S E P2")
                .price(BigDecimal.valueOf(11)).stockQuantity(1).category(c2).build());
        em.persist(Product.builder().name("S E P3")
                .price(BigDecimal.valueOf(12)).stockQuantity(1).category(c3).build());
        em.persist(Product.builder().name("S E P4")
                .price(BigDecimal.valueOf(13)).stockQuantity(1).build()); // без категории
        em.flush();
        em.clear();

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();

        // Фаза A: наивный сценарий — 1 + 3 = 4 (null не стоит запроса)
        statistics.clear();
        List<Product> naive = productRepository.findAll();
        for (Product product : naive) {
            if (product.getCategory() != null) {
                product.getCategory().getName();
            }
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("наивный сценарий: 1 + 3 = 4")
                .isEqualTo(4);

        // Фаза B: ВАШ метод — ровно 1 запрос
        em.clear();
        statistics.clear();
        List<Product> loaded = TaskTestSupport.invoke(productRepository,
                "findAllWithCategoryLoaded", new Class<?>[]{});

        assertThat(statistics.getPrepareStatementCount())
                .as("fetch join / entity graph: один запрос")
                .isEqualTo(1);
        // все 4 товара, включая товар без категории (LEFT-семантика)
        assertThat(loaded).extracting(Product::getName)
                .containsExactlyInAnyOrder("S E P1", "S E P2", "S E P3", "S E P4");
        assertThat(loaded.stream().filter(p -> p.getCategory() == null).count())
                .as("товар с null-категорией не должен теряться")
                .isEqualTo(1);
        assertThat(loaded.stream().filter(p -> p.getCategory() != null))
                .allSatisfy(p ->
                        assertThat(Hibernate.isInitialized(p.getCategory())).isTrue());
        Set<String> categoryNames = loaded.stream()
                .filter(p -> p.getCategory() != null)
                .map(p -> p.getCategory().getName())
                .collect(java.util.stream.Collectors.toSet());
        assertThat(categoryNames)
                .containsExactlyInAnyOrder("S E C1", "S E C2", "S E C3");

        // доступ к категориям после загрузки — без доп. SQL
        statistics.clear();
        for (Product product : loaded) {
            if (product.getCategory() != null) {
                product.getCategory().getName();
            }
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("категории уже инициализированы")
                .isZero();
    }
}
