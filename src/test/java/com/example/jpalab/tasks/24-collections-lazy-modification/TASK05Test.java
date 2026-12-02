package com.example.jpalab.tasks.t24;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 24, задание 05. @EntityGraph для @OneToMany: предикат и граф
 * сущности — одним запросом. После загрузки коллекции инициализированы:
 * доступ к ним вне транзакции безопасен, N+1 отсутствует.
 *
 * Контракт задания: в CategoryRepository метод
 *   List&lt;Category&gt; findByNameContaining(String fragment)
 * с аннотацией @EntityGraph, указывающей коллекцию products.
 */
@SpringBootTest
class TASK05Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager em;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> {
            productRepository.deleteAll();
            categoryRepository.deleteAll();
        });
    }

    private Statistics stats() {
        return em.unwrap(Session.class).getSessionFactory().getStatistics();
    }

    private Long[] seedCat(String name, int n) {
        return tx.execute(status -> {
            Category c = Category.builder().name(name).build();
            for (int i = 0; i < n; i++) {
                Product p = Product.builder()
                        .name(name + " P" + i)
                        .price(BigDecimal.ONE)
                        .stockQuantity(1)
                        .category(c)
                        .build();
                c.getProducts().add(p);
            }
            categoryRepository.save(c);
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            c.getProducts().forEach(p -> ids.add(p.getId()));
            return ids.toArray(new Long[0]);
        });
    }

    private int accessibleOutsideTx(List<Category> cats) {
        int ok = 0;
        for (Category c : cats) {
            try {
                c.getProducts().size();
                ok++;
            } catch (RuntimeException e) {
                // LazyInitializationException — коллекция не была загружена
            }
        }
        return ok;
    }

    @Test
    @SuppressWarnings("unchecked")
    void entityGraphLoadsCollectionWithoutNPlus1() {
        seedCat("T24-05 X0", 2);
        seedCat("T24-05 X1", 1);
        seedCat("T24-05 X2", 0);
        seedCat("T24-05 X3", 1);
        seedCat("T24-05 Y0", 3);

        stats().clear();
        List<Category> cats = TaskTestSupport.invoke(categoryRepository,
                "findByNameContaining", new Class<?>[]{String.class}, "T24-05 X");

        assertThat(stats().getPrepareStatementCount())
                .as("предикат + граф — ровно 1 запрос: N+1 на коллекциях отсутствует")
                .isEqualTo(1);
        assertThat(cats)
                .as("декоя (Y0) нет; пустая категория (X2) в результате")
                .hasSize(4);
        assertThat(cats.stream().map(Category::getName).sorted().toList())
                .containsExactly("T24-05 X0", "T24-05 X1", "T24-05 X2", "T24-05 X3");
        assertThat(accessibleOutsideTx(cats))
                .as("по @EntityGraph коллекции загружены вместе с сущностями: "
                        + "доступ вне транзакции не бросает исключений")
                .isEqualTo(4);
        assertThat(cats.stream().mapToInt(c -> c.getProducts().size()).sum()).isEqualTo(4);
    }
}
