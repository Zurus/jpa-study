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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 21, задание 05. em.detach(): сущность выводится из PC;
 * повторная загрузка по id читает строку заново (новый SELECT, новая
 * инстанция), а изменение, внесённое в detached-инстанцию, теряется —
 * контекст его не отслеживает и в БД оно не попадает.
 *
 * Контракт задания: ProductCacheService#reloadAfterDetach(Long id) —
 * загрузить товар по id, выполнить em.detach(...), изменить цену у
 * DETACHED-инстанции (например, на 66.00), загрузить товар по id
 * снова и вернуть НОВУЮ сущность.
 *
 * До реализации тест красный: бина 'productCacheService' нет.
 */
@SpringBootTest
class TASK05Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbc;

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
    void detachedChangeIsLostOnReload() {
        Product p = seedProduct("T21-05 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            stats().clear();
            Product reloaded = TaskTestSupport.invoke(requireService(),
                    "reloadAfterDetach", new Class<?>[]{Long.class}, p.getId());
            assertThat(reloaded).as("метод вернул сущность").isNotNull();
            assertThat(reloaded.getPrice())
                    .as("изменение detached-инстанции не попало ни в PC, ни в результат повторной загрузки")
                    .isEqualByComparingTo("10.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("первая загрузка + загрузка после em.detach() = 2 SELECT")
                    .isEqualTo(2);

            Product now = em.find(Product.class, p.getId());
            assertThat(now).as("новая сущность снова в PC").isSameAs(reloaded);
            return null;
        });

        BigDecimal inDb = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, p.getId());
        assertThat(inDb)
                .as("commit транзакции не записал изменение detached-инстанции")
                .isEqualByComparingTo("10.00");
    }
}
