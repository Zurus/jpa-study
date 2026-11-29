package com.example.jpalab.tasks.t23;

import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.Tag;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.repository.TagRepository;
import com.example.jpalab.service.ProductTagService;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 08. @BatchSize для LAZY-коллекций (mappedBy-сторона
 * @ManyToMany: Tag.products).
 *
 * Данные: 5 тегов; T1 — 2 товара, остальные — по одному (всего 6 товаров).
 * Наивный цикл «загрузить теги + в цикле getProducts()» без batch-настройки
 * даёт 1 + 5 = 6 запросов. С аннотацией @BatchSize(size = 2) Hibernate
 * собирает неинициализированные коллекции одного роля в IN-батчи по
 * 2 id: 5 коллекций -> 3 IN-запроса, итого 1 + 3 = 4.
 *
 * Два артефакта:
 *  1) @BatchSize(size = 2) на поле `products` сущности `Tag`
 *     (именно Hibernate-аннотация org.hibernate.annotations.BatchSize —
 *     в Hibernate 6.4 у неё атрибут size, а не batchSize);
 *  2) `List<String> allTagProductNames()` в `ProductTagService` —
 *     наивный цикл: все теги + строки "имяТега::имяТовара".
 */
@DataJpaTest
@Import(ProductTagService.class)
class TASK08Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private ProductTagService productTagService;

    @PersistenceContext
    private EntityManager em;

    @Test
    void batchSizeCollapsesLazyCollectionQueries() {
        Tag[] tags = new Tag[5];
        for (int i = 0; i < 5; i++) {
            tags[i] = tagRepository.save(Tag.builder().name("S H T" + (i + 1)).build());
        }
        for (int i = 0; i < 6; i++) {
            // T1 получает 2 товара, остальные теги — по одному
            Tag tag = tags[i < 2 ? 0 : i - 1];
            productRepository.save(Product.builder()
                    .name("S H P" + (i + 1))
                    .price(BigDecimal.valueOf(10 + i, 2))
                    .stockQuantity(1)
                    .productTags(new HashSet<>(Set.of(tag)))
                    .build());
        }
        em.flush();
        em.clear();

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();

        List<String> rows = TaskTestSupport.invoke(productTagService,
                "allTagProductNames", new Class<?>[]{});

        // все 6 пар "тег::товар" на месте
        assertThat(rows).containsExactlyInAnyOrder(
                "S H T1::S H P1", "S H T1::S H P2",
                "S H T2::S H P3", "S H T3::S H P4", "S H T4::S H P5", "S H T5::S H P6");

        // 1 SELECT по тегам + 3 IN-батча (ceil(5 / batchSize=2)) = 4
        assertThat(statistics.getPrepareStatementCount())
                .as("@BatchSize(size=2): 1 + ceil(5/2) = 4 запроса, а не 6")
                .isEqualTo(4);
    }
}
