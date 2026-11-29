package com.example.jpalab.tasks.t23;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ProductService;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Hibernate;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 23, задание 10. Ловушка: JOIN FETCH + Pageable и её решение.
 *
 * Данные: 3 категории "S J A" (2 товара), "S J B" (2), "S J C" (0).
 *
 * Почему наивный «fetch join + Pageable» ломает пагинацию (тест сам):
 *  (а) count-запрос такого запроса считает joined-строки, а не категории:
 *      2 + 2 + 1 (строка left join'а пустой категории) = 5 вместо 3 —
 *      totalPages/totalElements неверны, появляется призрачная страница;
 *  (б) само ограничение строк в Hibernate 6.4 по fetch join'у коллекции
 *      накладывается на УНИКАЛЬНЫЕ сущности (защита от дублей), поэтому
 *      содержимое страницы корректно — ломается именно метаданные.
 *
 * Решение (ВАШ артефакт): `Page<Category> pageCategoriesWithProducts(Pageable)`
 * в `ProductService` — двухшаговая пагинация:
 *  1) count по категориям (1 запрос);
 *  2) id категорий страницы (1 запрос);
 *  3) left join fetch по этим id (1 запрос) — коллекции страницы
 *     загружаются одним доп. запросом, N+1 отсутствует.
 * Тест: страница 0 (size 2) — 2 категории с загруженными коллекциями,
 * totalElements = 3, ровно 3 запроса; страница 1 — 1 категория (пустая),
 * hasNext = false, ровно 3 запроса.
 */
@DataJpaTest
@Import(ProductService.class)
class TASK10Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductService productService;

    @PersistenceContext
    private EntityManager em;

    @Test
    void joinFetchPageableTrapAndTwoStepSolution() {
        Category a = categoryRepository.save(Category.builder().name("S J A").build());
        Category b = categoryRepository.save(Category.builder().name("S J B").build());
        categoryRepository.save(Category.builder().name("S J C").build()); // пустая
        for (int j = 0; j < 2; j++) {
            productRepository.save(Product.builder().name("S J A P" + j)
                    .price(BigDecimal.valueOf(10 + j, 2)).stockQuantity(1).category(a).build());
            productRepository.save(Product.builder().name("S J B P" + j)
                    .price(BigDecimal.valueOf(20 + j, 2)).stockQuantity(1).category(b).build());
        }
        em.flush();
        em.clear();

        // (а) count через join считает joined-строки: 2 + 2 + 1 = 5, а не 3
        Long joinedCount = (Long) em.createQuery(
                "select count(c) from Category c left join c.products", Long.class)
                .getSingleResult();
        assertThat(joinedCount)
                .as("count с join считает joined-строки, включая строку пустой категории")
                .isEqualTo(5L);

        // (б) H6.4 ограничивает fetch join по уникальным сущностям:
        //     «страница size 2» из join-запроса — это 2 КАТЕГОРИИ, а не 2 строки
        List<Category> limited = em.createQuery(
                "select c from Category c left join fetch c.products order by c.id", Category.class)
                .setMaxResults(2)
                .getResultList();
        assertThat(limited).extracting(Category::getName)
                .containsExactlyInAnyOrder("S J A", "S J B");

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();

        // Решение: страница 0 — ровно 3 запроса (count + ids + fetch)
        em.clear();
        statistics.clear();
        Page<?> page0 = TaskTestSupport.invoke(productService,
                "pageCategoriesWithProducts", new Class<?>[]{Pageable.class},
                PageRequest.of(0, 2));

        assertThat(statistics.getPrepareStatementCount())
                .as("двухшаговая пагинация: count + ids + fetch = 3 запроса")
                .isEqualTo(3);
        assertThat(page0.getTotalElements())
                .as("totalElements — число категорий, а не joined-строк")
                .isEqualTo(3);
        assertThat(page0.getTotalPages()).isEqualTo(2);
        assertThat(page0.hasNext()).isTrue();
        assertThat(page0.getContent()).hasSize(2);
        assertThat(page0.getContent()).extracting(o -> ((Category) o).getName())
                .containsExactlyInAnyOrder("S J A", "S J B");
        for (Object o : page0.getContent()) {
            Category category = (Category) o;
            assertThat(Hibernate.isInitialized(category.getProducts()))
                    .as("коллекции страницы уже загружены: " + category.getName())
                    .isTrue();
            assertThat(category.getProducts()).hasSize(2);
        }

        // Страница 1 — оставшаяся (пустая) категория
        em.clear();
        statistics.clear();
        Page<?> page1 = TaskTestSupport.invoke(productService,
                "pageCategoriesWithProducts", new Class<?>[]{Pageable.class},
                PageRequest.of(1, 2));

        assertThat(statistics.getPrepareStatementCount())
                .as("вторая страница: тоже ровно 3 запроса")
                .isEqualTo(3);
        assertThat(page1.getContent()).hasSize(1);
        assertThat(page1.getContent()).extracting(o -> ((Category) o).getName())
                .containsExactly("S J C");
        for (Object o : page1.getContent()) {
            Category category = (Category) o;
            assertThat(Hibernate.isInitialized(category.getProducts())).isTrue();
            assertThat(category.getProducts()).isEmpty();
        }
        assertThat(page1.hasNext()).isFalse();
    }
}
