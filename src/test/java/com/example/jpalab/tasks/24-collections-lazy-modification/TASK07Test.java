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
 * Тема 24, задание 07. Добавление элемента в LAZY-коллекцию: в этом
 * стеке (Hibernate 6.4) чистое добавление в НЕинициализированную
 * коллекцию не требует её загрузки — за операцию 2 SQL
 * (SELECT категории + INSERT товара с FK).
 *
 * Контракт задания: метод сервиса
 *   Product addProductToCategory(Long categoryId, String productName)
 * в одной транзакции находит Category, добавляет новый Product
 * (price 100.00, stockQuantity 5, связанный с категорией с обеих сторон)
 * в коллекцию products и возвращает сохранённый Product.
 */
@SpringBootTest
class TASK07Test {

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

    /** Нейтивное (мимо L1-кэша) число товаров категории. */
    private int countProducts(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where category_id = :id")
                .setParameter("id", catId).getSingleResult()).intValue());
    }

    /** Нейтивный FK-ключ товара. */
    private Long categoryOf(Long productId) {
        return tx.execute(status -> (Long) em.createNativeQuery(
                "select category_id from products where id = :id")
                .setParameter("id", productId).getSingleResult());
    }

    @Test
    void addProductToLazyCollection() {
        Long[] ids = seedCat("T24-07 CAT", 2);

        stats().clear();
        Product added = TaskTestSupport.invoke(requireService(),
                "addProductToCategory", new Class<?>[]{Long.class, String.class},
                ids[0], "T24-07 NEW");

        assertThat(added).as("метод возвращает сохранённый Product").isNotNull();
        assertThat(added.getName()).isEqualTo("T24-07 NEW");
        assertThat(added.getId()).as("сущность persist-ся (id присвоен)").isNotNull();

        assertThat(stats().getPrepareStatementCount())
                .as("в этом стеке добавление в НЕинициализированную LAZY-коллекцию "
                        + "не грузит коллекцию: SELECT категории (1) + INSERT товара (1) = 2 SQL")
                .isEqualTo(2);

        assertThat(countProducts(ids[0]))
                .as("в БД у категории стало 3 товара")
                .isEqualTo(3);
        assertThat(categoryOf(added.getId()))
                .as("двунаправленная связь: FK нового товара указывает на категорию")
                .isEqualTo(ids[0]);
    }
}
