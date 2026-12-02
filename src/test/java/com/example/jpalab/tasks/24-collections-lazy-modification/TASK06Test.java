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
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 24, задание 06. Обход коллекций у нескольких категорий: наивный
 * вариант (plain select + доступ к коллекции у каждой) — 1 + N запросов;
 * исправленный (fetch join) — 1 запрос и загруженные коллекции.
 *
 * Контракт задания: метод сервиса
 *   TraversalReport compareNaiveAndFixed(String namePrefix)
 * в двух отдельных транзакциях (TransactionTemplate) сравнивает наивный
 * обход и обход через fetch join, замеряет prepared statements в каждой
 * фазе и возвращает com.example.jpalab.dto.TraversalReport
 * (int naiveSql, int fixedSql, List&lt;Category&gt; fixedCategories).
 */
@SpringBootTest
class TASK06Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationContext applicationContext;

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

    private Object requireService() {
        try {
            return applicationContext.getBean("collectionBehaviorService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'collectionBehaviorService'. Создайте @Service "
                    + "com.example.jpalab.service.CollectionBehaviorService в src/main/java.", e);
        }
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

    private static Object accessor(Object record, String name) {
        try {
            return record.getClass().getMethod(name).invoke(record);
        } catch (Exception e) {
            throw new AssertionError("У возвращённого отчёта нет аксессора " + name
                    + " (проверьте компоненты record com.example.jpalab.dto.TraversalReport)", e);
        }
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
    void naiveTraversalVsFixedTraversal() {
        seedCat("T24-06 X0", 2);
        seedCat("T24-06 X1", 1);
        seedCat("T24-06 X2", 1);
        seedCat("T24-06 X3", 0);

        Object report = TaskTestSupport.invoke(requireService(),
                "compareNaiveAndFixed", new Class<?>[]{String.class}, "T24-06 X");
        assertThat(report).as("метод возвращает отчёт TraversalReport").isNotNull();

        assertThat(accessor(report, "naiveSql"))
                .as("наивный обход: 1 запрос на список категорий + 1 SELECT коллекции "
                        + "на каждую из 4 (пустая коллекция тоже стоит SELECT) = 5")
                .isEqualTo(5);
        assertThat(accessor(report, "fixedSql"))
                .as("исправленный обход через fetch join — ровно 1 запрос")
                .isEqualTo(1);

        List<Category> fixed = (List<Category>) accessor(report, "fixedCategories");
        assertThat(fixed).hasSize(4);
        assertThat(accessibleOutsideTx(fixed))
                .as("после исправленного обхода коллекции загружены: "
                        + "доступ вне транзакции безопасен")
                .isEqualTo(4);
        assertThat(fixed.stream().mapToInt(c -> c.getProducts().size()).sum()).isEqualTo(4);
    }
}
