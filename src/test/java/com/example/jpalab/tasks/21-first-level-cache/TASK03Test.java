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
 * Тема 21, задание 03. Изменённая managed-сущность «живёт» в PC: все
 * последующие загрузки по id в той же транзакции возвращают ту же
 * инстанцию с новым значением (без SQL), а в БД изменение появится
 * только на commit.
 *
 * Контракт задания: ProductCacheService#changePriceInContext(Long id,
 * BigDecimal newPrice) — загрузить товар, изменить цену на newPrice,
 * вернуть сущность (без flush: изменение должно жить в контексте,
 * а не в БД, до commit).
 *
 * До реализации тест красный: бина 'productCacheService' нет.
 */
@SpringBootTest
class TASK03Test {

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
    void dirtyEntityIsLiveInContextBeforeFlush() {
        Product p = seedProduct("T21-03 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            Product a = TaskTestSupport.invoke(requireService(),
                    "changePriceInContext", new Class<?>[]{Long.class, BigDecimal.class},
                    p.getId(), new BigDecimal("77.00"));
            assertThat(a).isNotNull();
            assertThat(a.getPrice()).as("цена изменена в контексте").isEqualByComparingTo("77.00");

            stats().clear();
            Product c = em.find(Product.class, p.getId());
            assertThat(c).as("повторная загрузка по id — та же (изменённая) инстанция").isSameAs(a);
            assertThat(c.getPrice())
                    .as("любое «чтение» из PC видит изменённое значение до flush")
                    .isEqualByComparingTo("77.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("загрузка по id из PC — без SQL")
                    .isEqualTo(0);

            BigDecimal inDb = jdbc.queryForObject(
                    "select price from products where id = ?", BigDecimal.class, p.getId());
            assertThat(inDb)
                    .as("до commit транзакции в БД (внешнее соединение) лежит старая цена")
                    .isEqualByComparingTo("10.00");
            return null;
        });

        BigDecimal inDbAfter = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, p.getId());
        assertThat(inDbAfter).as("после commit изменение записано в БД").isEqualByComparingTo("77.00");
    }
}
