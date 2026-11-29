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
 * Тема 21, задание 06. em.refresh(): значение сущности в PC
 * перезаписывается значением из БД — dirty-изменение отбрасывается
 * (в отличие от rollback: refresh не отменяет транзакцию, а
 * синхронизирует кэш с БД).
 *
 * Контракт задания: ProductCacheService#refreshAfterChange(Long id) —
 * загрузить товар по id, увеличить его цену на 100 (любое изменение),
 * выполнить em.refresh(сущность) и вернуть её.
 *
 * До реализации тест красный: бина 'productCacheService' нет.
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
    void refreshOverwritesContextValueWithDatabaseState() {
        Product p = seedProduct("T21-06 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            stats().clear();
            Product refreshed = TaskTestSupport.invoke(requireService(),
                    "refreshAfterChange", new Class<?>[]{Long.class}, p.getId());
            assertThat(refreshed).isNotNull();
            assertThat(refreshed.getPrice())
                    .as("em.refresh перезаписал значение в PC значением из БД (изменение отброшено)")
                    .isEqualByComparingTo("10.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("загрузка + refresh = 2 SELECT; UPDATE не выполнялся")
                    .isEqualTo(2);
            return null;
        });

        BigDecimal inDb = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, p.getId());
        assertThat(inDb)
                .as("commit не записал изменение: refresh отбросил dirty-состояние")
                .isEqualByComparingTo("10.00");
    }
}
