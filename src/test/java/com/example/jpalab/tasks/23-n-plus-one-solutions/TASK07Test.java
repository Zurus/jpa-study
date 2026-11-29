package com.example.jpalab.tasks.t23;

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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 07. N+1 на @ElementCollection: список Product и
 * обращение к LAZY-коллекции tags (Set&lt;String&gt;); лечение
 * JOIN FETCH / @EntityGraph.
 *
 * Данные: 3 товара: R1 — 2 строковых тега, R2 — 1, R3 — 0.
 * @ElementCollection — LAZY-коллекция, по одному SELECT на каждый
 * владелец при обращении (включая пустую).
 *
 * Фаза A (тест сам): наивный цикл — 1 + 3 = 4.
 * Фаза B (ВАШ метод): `List<Product> findAllWithTagsLoaded()` в
 * `ProductRepository` — ровно 1 запрос, 3 товара, строковые множества
 * уже загружены.
 */
@DataJpaTest
class TASK07Test {

    @Autowired
    private ProductRepository productRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void elementCollectionNPlus1DetectionAndFix() {
        productRepository.save(Product.builder().name("S G R1")
                .price(BigDecimal.TEN).stockQuantity(1)
                .tags(new HashSet<>(Set.of("red", "blue"))).build());
        productRepository.save(Product.builder().name("S G R2")
                .price(BigDecimal.valueOf(11)).stockQuantity(1)
                .tags(new HashSet<>(Set.of("green"))).build());
        productRepository.save(Product.builder().name("S G R3")
                .price(BigDecimal.valueOf(12)).stockQuantity(1).build()); // без тегов
        em.flush();
        em.clear();

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();

        // Фаза A: наивный сценарий — 1 + 3 = 4
        statistics.clear();
        int total = 0;
        for (Product product : productRepository.findAll()) {
            total += product.getTags().size();
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("наивный сценарий: 1 + 3 = 4")
                .isEqualTo(4);
        assertThat(total).isEqualTo(3);

        // Фаза B: ВАШ метод — ровно 1 запрос
        em.clear();
        statistics.clear();
        List<Product> loaded = TaskTestSupport.invoke(productRepository,
                "findAllWithTagsLoaded", new Class<?>[]{});

        assertThat(statistics.getPrepareStatementCount())
                .as("fetch join / entity graph: один запрос")
                .isEqualTo(1);
        assertThat(loaded).extracting(Product::getName)
                .containsExactlyInAnyOrder("S G R1", "S G R2", "S G R3");
        assertThat(loaded.stream().map(System::identityHashCode).distinct().count())
                .isEqualTo(3);
        assertThat(loaded).allSatisfy(p ->
                assertThat(Hibernate.isInitialized(p.getTags())).isTrue());
        for (Product product : loaded) {
            Set<String> tags = new HashSet<>(product.getTags());
            if ("S G R1".equals(product.getName())) {
                assertThat(tags).containsExactlyInAnyOrder("red", "blue");
            } else if ("S G R2".equals(product.getName())) {
                assertThat(tags).containsExactlyInAnyOrder("green");
            } else {
                assertThat(tags).isEmpty();
            }
        }

        // доступ к коллекциям после загрузки — без доп. SQL
        statistics.clear();
        for (Product product : loaded) {
            product.getTags().size();
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("коллекции уже инициализированы")
                .isZero();
    }
}
