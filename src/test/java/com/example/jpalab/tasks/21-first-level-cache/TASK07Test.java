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
 * Тема 21, задание 07. Устаревание L1-кэша в долго открытой
 * транзакции: первая загрузка положила сущность в PC; внешний
 * коммит (другое соединение) изменил строку в БД; повторная
 * загрузка по id внутри той же транзакции НЕ перечитывает строку —
 * identity map возвращает ту же инстанцию со старым значением
 * (0 SQL), хотя в БД уже новое.
 *
 * Контракт задания: ProductCacheService#rereadInSameContext(Long id) —
 * загрузить товар по id (в контексте текущей транзакции) и вернуть
 * сущность. «Долгий» контекст и внешний коммит строит тест.
 *
 * До реализации тест красный: бина 'productCacheService' нет.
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
    void longContextKeepsStaleValueUntilClear() {
        Product p = seedProduct("T21-07 P", new BigDecimal("10.00"), 5);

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
                    "rereadInSameContext", new Class<?>[]{Long.class}, p.getId());
            assertThat(b)
                    .as("повторная загрузка по id — hit по identity map, та же инстанция")
                    .isSameAs(a);
            assertThat(b.getPrice())
                    .as("L1-кэш в долго открытой транзакции держит старое значение")
                    .isEqualByComparingTo("10.00");
            assertThat(stats().getPrepareStatementCount())
                    .as("повторная загрузка по id не выполнила SQL")
                    .isEqualTo(0);

            BigDecimal inDb = jdbc.queryForObject(
                    "select price from products where id = ?", BigDecimal.class, p.getId());
            assertThat(inDb).as("в БД уже новое значение (внешний коммит)").isEqualByComparingTo("20.00");
            return null;
        });
    }
}
