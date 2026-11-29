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
 * Тема 21, задание 09. flush ≠ clear: em.flush() записывает dirty-
 * изменение в БД (UPDATE в рамках текущей транзакции), но сущность
 * остаётся managed в PC — повторная загрузка по id не выполняет
 * новый SELECT.
 *
 * Контракт задания: ProductCacheService#flushKeepsEntityManaged(Long id,
 * BigDecimal newPrice) — загрузить товар по id, изменить цену на
 * newPrice, выполнить em.flush(), загрузить по id снова и вернуть
 * сущность.
 *
 * До реализации тест красный: бина 'productCacheService' нет.
 */
@SpringBootTest
class TASK09Test {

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
    void flushWritesUpdateButKeepsEntityManaged() {
        Product p = seedProduct("T21-09 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            stats().clear();
            Product after = TaskTestSupport.invoke(requireService(),
                    "flushKeepsEntityManaged", new Class<?>[]{Long.class, BigDecimal.class},
                    p.getId(), new BigDecimal("33.00"));
            assertThat(after).isNotNull();
            assertThat(after.getPrice()).isEqualByComparingTo("33.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("1 SELECT (загрузка) + 1 UPDATE (flush); повторная загрузка по id — из PC, без SQL")
                    .isEqualTo(2);

            Product now = em.find(Product.class, p.getId());
            assertThat(now)
                    .as("flush не отсоединяет сущность: она по-прежнему в PC")
                    .isSameAs(after);
            return null;
        });

        BigDecimal inDb = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, p.getId());
        assertThat(inDb).as("записанный flush'ом UPDATE закоммичен вместе с транзакцией")
                .isEqualByComparingTo("33.00");
    }
}
