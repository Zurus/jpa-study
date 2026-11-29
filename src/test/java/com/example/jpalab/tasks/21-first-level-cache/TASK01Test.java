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
 * Тема 21, задание 01. Повторный findById в одной транзакции — hit по
 * identity map (first-level cache persistence context).
 *
 * Контракт задания (см. tasks/21-first-level-cache/README.md):
 * сервис com.example.jpalab.service.ProductCacheService, метод
 *   Product loadProductTwice(Long id)
 * в одной транзакции два раза загружает товар по id и возвращает
 * сущность. Повторная загрузка по id не выполняет новый SELECT:
 * persistence context возвращает уже загруженную инстанцию.
 *
 * Тест НЕ транзакционный: реальная транзакция — через TransactionTemplate
 * (H2 READ COMMITTED); подсчёт SQL — Hibernate Statistics
 * (getPrepareStatementCount, clear() перед замером).
 * До реализации тест красный: бина 'productCacheService' нет.
 */
@SpringBootTest
class TASK01Test {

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
    void secondFindByIdInSameTransactionHitsIdentityMap() {
        Product p = seedProduct("T21-01 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            stats().clear();
            Product a = TaskTestSupport.invoke(requireService(),
                    "loadProductTwice", new Class<?>[]{Long.class}, p.getId());
            Product b = TaskTestSupport.invoke(requireService(),
                    "loadProductTwice", new Class<?>[]{Long.class}, p.getId());
            assertThat(a).as("загрузка вернула товар").isNotNull();
            assertThat(a.getName()).isEqualTo("T21-01 P");
            assertThat(a.getPrice()).isEqualByComparingTo("10.00");
            assertThat(b)
                    .as("повторная загрузка той же строки в той же транзакции возвращает ту же инстанцию (identity map)")
                    .isSameAs(a);
            assertThat(stats().getPrepareStatementCount())
                    .as("4 загрузки по id в одной транзакции дают ровно 1 SELECT: повторные — из PC, без SQL")
                    .isEqualTo(1);
            return null;
        });
    }
}
