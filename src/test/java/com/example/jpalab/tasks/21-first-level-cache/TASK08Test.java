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
 * Тема 21, задание 08. em.clear() как способ «выгнать» устаревшее
 * значение из PC: после внешнего коммита долго открытая транзакция
 * перечитывает строку (em.clear() + загрузка по id) и получает новое
 * значение в НОВОЙ инстанции (старая отсоединена).
 *
 * Контракт задания: ProductCacheService#clearAndReload(Long id) —
 * выполнить em.clear(), загрузить товар по id и вернуть сущность.
 * Начальное (устаревшее) состояние строит тест методом задания 07
 * rereadInSameContext.
 *
 * До реализации тест красный: бина 'productCacheService' нет
 * (либо нет метода rereadInSameContext из задания 07).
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
    void clearAndReloadSeesExternalCommit() {
        Product p = seedProduct("T21-08 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            stats().clear();
            Product a = TaskTestSupport.invoke(requireService(),
                    "rereadInSameContext", new Class<?>[]{Long.class}, p.getId());
            assertThat(a).isNotNull();
            assertThat(a.getPrice()).isEqualByComparingTo("10.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("первая загрузка — 1 SELECT")
                    .isEqualTo(1);

            // внешний коммит: другое соединение пула, autocommit
            jdbc.update("update products set price = ? where id = ?",
                    new BigDecimal("20.00"), p.getId());

            stats().clear();
            Product b = TaskTestSupport.invoke(requireService(),
                    "clearAndReload", new Class<?>[]{Long.class}, p.getId());
            assertThat(b).as("после em.clear() старая инстанция не в PC — это новая").isNotSameAs(a);
            assertThat(b.getPrice())
                    .as("загрузка после clear видит внешний коммит")
                    .isEqualByComparingTo("20.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("после clear загрузка читает строку заново — 1 SELECT")
                    .isEqualTo(1);
            return null;
        });
    }
}
