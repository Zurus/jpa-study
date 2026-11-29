package com.example.jpalab.tasks.t23;

import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.Tag;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.repository.TagRepository;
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
 * Тема 23, задание 06. N+1 на @ManyToMany: список Product и обращение
 * к LAZY-коллекции productTags (владельская сторона); лечение
 * JOIN FETCH / @EntityGraph.
 *
 * Данные: 3 тега и 3 товара: Q1 — 2 тега, Q2 — 1 тег, Q3 — 0 тегов.
 * Пустая коллекция тоже стоит SELECT (LAZY-инициализация пустого
 * множества — отдельный запрос).
 *
 * Фаза A (тест сам): наивный цикл — 1 + 3 = 4.
 * Фаза B (ВАШ метод): `List<Product> findAllWithProductTagsLoaded()` в
 * `ProductRepository` — ровно 1 запрос, 3 УНИКАЛЬНЫХ товара (общий тег
 * не «мультиплицирует» результат), множества тегов уже загружены.
 */
@DataJpaTest
class TASK06Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TagRepository tagRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void manyToManyNPlus1DetectionAndFix() {
        Tag t1 = tagRepository.save(Tag.builder().name("S F T1").build());
        Tag t2 = tagRepository.save(Tag.builder().name("S F T2").build());
        Tag t3 = tagRepository.save(Tag.builder().name("S F T3").build());
        productRepository.save(Product.builder().name("S F Q1")
                .price(BigDecimal.TEN).stockQuantity(1)
                .productTags(new HashSet<>(Set.of(t1, t2))).build());
        productRepository.save(Product.builder().name("S F Q2")
                .price(BigDecimal.valueOf(11)).stockQuantity(1)
                .productTags(new HashSet<>(Set.of(t3))).build());
        productRepository.save(Product.builder().name("S F Q3")
                .price(BigDecimal.valueOf(12)).stockQuantity(1).build()); // без тегов
        em.flush();
        em.clear();

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();

        // Фаза A: наивный сценарий — 1 + 3 = 4 (пустая коллекция тоже стоит SELECT)
        statistics.clear();
        int totalTags = 0;
        for (Product product : productRepository.findAll()) {
            totalTags += product.getProductTags().size();
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("наивный сценарий: 1 + 3 = 4")
                .isEqualTo(4);
        assertThat(totalTags).isEqualTo(3);

        // Фаза B: ВАШ метод — ровно 1 запрос
        em.clear();
        statistics.clear();
        List<Product> loaded = TaskTestSupport.invoke(productRepository,
                "findAllWithProductTagsLoaded", new Class<?>[]{});

        assertThat(statistics.getPrepareStatementCount())
                .as("fetch join / entity graph: один запрос")
                .isEqualTo(1);
        // 3 УНИКАЛЬНЫХ товара (общий тег не мультиплицирует результат)
        assertThat(loaded).extracting(Product::getName)
                .containsExactlyInAnyOrder("S F Q1", "S F Q2", "S F Q3");
        assertThat(loaded.stream().map(System::identityHashCode).distinct().count())
                .isEqualTo(3);
        assertThat(loaded).allSatisfy(p ->
                assertThat(Hibernate.isInitialized(p.getProductTags())).isTrue());
        // содержимое множеств сохранено
        for (Product product : loaded) {
            Set<String> tagNames = product.getProductTags().stream()
                    .map(Tag::getName).collect(java.util.stream.Collectors.toSet());
            if ("S F Q1".equals(product.getName())) {
                assertThat(tagNames).containsExactlyInAnyOrder("S F T1", "S F T2");
            } else if ("S F Q2".equals(product.getName())) {
                assertThat(tagNames).containsExactlyInAnyOrder("S F T3");
            } else {
                assertThat(tagNames).isEmpty();
            }
        }

        // доступ к коллекциям после загрузки — без доп. SQL
        statistics.clear();
        for (Product product : loaded) {
            product.getProductTags().size();
        }
        assertThat(statistics.getPrepareStatementCount())
                .as("коллекции уже инициализированы")
                .isZero();
    }
}
