package com.example.jpalab.tasks.t21;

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
 * Тема 21, задание 04. em.clear() сбрасывает first-level cache: все
 * сущности отсоединяются, повторная загрузка той же строки читает её
 * заново из БД (новый SELECT, новая инстанция).
 *
 * Контракт задания: ProductCacheService#reloadAfterClear(Long id) —
 * загрузить товар по id, выполнить em.clear(), загрузить по id снова и
 * вернуть перезагруженную сущность.
 *
 * До реализации тест красный: бина 'productCacheService' нет.
 */
@SpringBootTest
class TASK04Test {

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

    private Product seedProduct(String name, BigDecimal price, int stock) {
        return tx.execute(status -> productRepository.save(
                Product.builder().name(name).price(price).stockQuantity(stock).build()));
    }

    private Statistics stats() {
        return em.unwrap(Session.class).getSessionFactory().getStatistics();
    }

    @Test
    void clearForcesReloadFromDatabase() {
        Product p = seedProduct("T21-04 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            stats().clear();
            Product reloaded = TaskTestSupport.invoke(requireService(),
                    "reloadAfterClear", new Class<?>[]{Long.class}, p.getId());
            assertThat(reloaded).as("метод вернул перезагруженную сущность").isNotNull();
            assertThat(reloaded.getPrice()).isEqualByComparingTo("10.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("первая загрузка + загрузка после em.clear() = 2 SELECT (clear сбросил кэш)")
                    .isEqualTo(2);

            Product now = em.find(Product.class, p.getId());
            assertThat(now).as("перезагруженная сущность снова в PC").isSameAs(reloaded);
            return null;
        });
    }
}
