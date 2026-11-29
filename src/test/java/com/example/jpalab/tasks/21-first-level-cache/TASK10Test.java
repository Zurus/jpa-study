package com.example.jpalab.tasks.t21;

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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 21, задание 10. Identity map покрывает и ассоциации: LAZY-
 * @ManyToOne загружается одним SELECT'ом при первом обращении,
 * и у двух товаров одной категории это ОДНА и та же инстанция
 * категории в PC (второе обращение — без SQL).
 *
 * Контракт задания: ProductCacheService#readSharedCategoryName(Long idA,
 * Long idB) — загрузить два товара по id, почитать имя категории у
 * каждого и вернуть это имя (оба товара из данных теста имеют одну
 * и ту же категорию).
 *
 * До реализации тест красный: бина 'productCacheService' нет.
 */
@SpringBootTest
class TASK10Test {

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
            return applicationContext.getBean("productCacheService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'productCacheService'. Создайте @Service "
                    + "com.example.jpalab.service.ProductCacheService в src/main/java.", e);
        }
    }

    private Statistics stats() {
        return em.unwrap(Session.class).getSessionFactory().getStatistics();
    }

    @Test
    void sharedLazyCategoryIsLoadedOnce() {
        Category cat = tx.execute(status ->
                categoryRepository.save(Category.builder().name("T21-10 CAT").build()));
        Product pa = tx.execute(status -> productRepository.save(Product.builder()
                .name("T21-10 A").price(new BigDecimal("1.00")).stockQuantity(1)
                .category(cat).build()));
        Product pb = tx.execute(status -> productRepository.save(Product.builder()
                .name("T21-10 B").price(new BigDecimal("2.00")).stockQuantity(1)
                .category(cat).build()));

        tx.execute(status -> {
            stats().clear();
            String name = TaskTestSupport.invoke(requireService(),
                    "readSharedCategoryName", new Class<?>[]{Long.class, Long.class},
                    pa.getId(), pb.getId());
            assertThat(name).as("общая категория обоих товаров прочитана").isEqualTo("T21-10 CAT");
            assertThat(stats().getPrepareStatementCount())
                    .as("2 SELECT по товарам + ровно 1 SELECT по общей LAZY-категории")
                    .isEqualTo(3);
            return null;
        });
    }
}
