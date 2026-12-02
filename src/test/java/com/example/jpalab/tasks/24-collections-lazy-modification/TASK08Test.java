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
 * Тема 24, задание 08. Удаление элемента LAZY-коллекции при
 * orphanRemoval = true: удаление элемента из коллекции (без em.remove)
 * приводит к каскадному DELETE дочерней строки. В этом стеке за
 * операцию 6 SQL: SELECT категории (1) + SELECT LAZY-коллекции (1) +
 * 3 DELETE вспомогательных строк (product_attributes, product_tag_link,
 * product_tags — у Product есть @ElementCollection и @ManyToMany) +
 * DELETE самой строки (1).
 *
 * Контракт задания: метод сервиса
 *   boolean removeProductFromCategory(Long categoryId, Long productId)
 * в одной транзакции находит Category, удаляет элемент с данным id из
 * коллекции products (orphanRemoval) и возвращает true.
 */
@SpringBootTest
class TASK08Test {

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

    private int countProducts(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where category_id = :id")
                .setParameter("id", catId).getSingleResult()).intValue());
    }

    private boolean rowExists(Long productId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where id = :id")
                .setParameter("id", productId).getSingleResult()).intValue()) == 1;
    }

    @Test
    void removeProductFromLazyCollection() {
        Long[] ids = seedCat("T24-08 CAT", 3);
        Long victim = ids[1]; // «T24-08 CAT P1»

        stats().clear();
        Boolean removed = TaskTestSupport.invoke(requireService(),
                "removeProductFromCategory", new Class<?>[]{Long.class, Long.class},
                ids[0], victim);
        assertThat(removed).as("элемент удалён из коллекции").isTrue();

        assertThat(stats().getPrepareStatementCount())
                .as("за операцию 6 SQL: SELECT категории (1) + SELECT LAZY-коллекции (1) "
                        + "+ 3 DELETE вспомогательных строк Product (product_attributes, "
                        + "product_tag_link, product_tags) + DELETE строки (1)")
                .isEqualTo(6);

        assertThat(rowExists(victim))
                .as("orphanRemoval: «осиротевшая» дочерняя строка удалена из БД")
                .isFalse();
        assertThat(countProducts(ids[0]))
                .as("остальные товары категории на месте")
                .isEqualTo(2);
    }
}
