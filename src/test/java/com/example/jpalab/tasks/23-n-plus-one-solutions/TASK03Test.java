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
 * Тема 23, задание 03. Лечение N+1 на @OneToMany через @EntityGraph.
 *
 * Данные: 4 категории "S C A0" (2 товара), "S C A1" (1), "S C A2" (0) и
 * "S C B0" (1 товар).
 * Фаза A (тест сам): findAll() + цикл по коллекциям + фильтрация по
 * префиксу в Java — 1 + 4 = 5 prepared statements.
 * Фаза B (ВАШ метод): `List<Category> findByNameStartingWith(String namePrefix)`
 * в `CategoryRepository` — derived-метод с аннотацией
 * @EntityGraph(attributePaths = "products"): предикат и граф коллекции
 * в одном запросе. Тест вызывает его с префиксом "S C A": ожидаются ровно
 * 3 категории (включая пустую "S C A2" — LEFT JOIN), 1 запрос, коллекции
 * уже загружены.
 */
@DataJpaTest
class TASK03Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void entityGraphEliminatesNPlus1OnOneToMany() {
        Category a0 = categoryRepository.save(Category.builder().name("S C A0").build());
        Category a1 = categoryRepository.save(Category.builder().name("S C A1").build());
        categoryRepository.save(Category.builder().name("S C A2").build()); // пустая
        Category b0 = categoryRepository.save(Category.builder().name("S C B0").build());
        productRepository.save(Product.builder().name("S C A0 P0")
                .price(BigDecimal.TEN).stockQuantity(1).category(a0).build());
        productRepository.save(Product.builder().name("S C A0 P1")
                .price(BigDecimal.valueOf(11)).stockQuantity(1).category(a0).build());
        productRepository.save(Product.builder().name("S C A1 P0")
                .price(BigDecimal.valueOf(12)).stockQuantity(1).category(a1).build());
        productRepository.save(Product.builder().name("S C B0 P0")
                .price(BigDecimal.valueOf(13)).stockQuantity(1).category(b0).build());
        em.flush();
        em.clear();

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();

        // Фаза A: наивный сценарий с фильтром в Java — 1 + 4 = 5
        statistics.clear();
        List<Category> naive = categoryRepository.findAll();
        for (Category category : naive) {
            category.getProducts().size();
        }
        long naiveMatches = naive.stream()
                .filter(c -> c.getName().startsWith("S C A"))
                .count();
        assertThat(statistics.getPrepareStatementCount())
                .as("наивный сценарий: 1 + 4 = 5")
                .isEqualTo(5);
        assertThat(naiveMatches).isEqualTo(3);

        // Фаза B: ВАШ метод с @EntityGraph — ровно 1 запрос
        em.clear();
        statistics.clear();
        List<Category> graphed = TaskTestSupport.invoke(categoryRepository,
                "findByNameStartingWith", new Class<?>[]{String.class}, "S C A");

        assertThat(statistics.getPrepareStatementCount())
                .as("@EntityGraph: предикат + граф коллекции одним запросом")
                .isEqualTo(1);
        // предикат сработал, пустая категория осталась (LEFT JOIN графа)
        assertThat(graphed).extracting(Category::getName)
                .containsExactlyInAnyOrder("S C A0", "S C A1", "S C A2");
        assertThat(graphed).allSatisfy(c ->
                assertThat(Hibernate.isInitialized(c.getProducts())).isTrue());

        // доступ к коллекциям — без доп. SQL
        statistics.clear();
        int total = graphed.stream().mapToInt(c -> c.getProducts().size()).sum();
        assertThat(total).isEqualTo(3);
        assertThat(statistics.getPrepareStatementCount())
                .as("коллекции уже инициализированы графом")
                .isZero();
    }
}
