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
 * Тема 21, задание 02. Identity map покрывает все формы загрузки:
 * загрузка по id (em.find) — short-circuit по PC (0 SQL после первой),
 * JPQL-запрос сущность — SELECT выполняется, но строка маппится на уже
 * загруженную инстанцию из PC (та же ссылка).
 *
 * Контракт задания: ProductCacheService#loadManagedById(Long id) —
 * загрузить товар по id как managed-сущность persistence context.
 *
 * До реализации тест красный: бина 'productCacheService' нет.
 */
@SpringBootTest
class TASK02Test {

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
    void loadByIdShortCircuitsButQueriesReuseInstance() {
        Product p = seedProduct("T21-02 P", new BigDecimal("10.00"), 5);

        tx.execute(status -> {
            stats().clear();
            Product a = TaskTestSupport.invoke(requireService(),
                    "loadManagedById", new Class<?>[]{Long.class}, p.getId());
            assertThat(a).as("загрузка по id вернула товар").isNotNull();
            assertThat(a.getPrice()).isEqualByComparingTo("10.00");

            Product c = em.find(Product.class, p.getId());
            assertThat(c).as("повторная загрузка по id — та же инстанция из PC").isSameAs(a);
            assertThat(stats().getPrepareStatementCount())
                    .as("повторная загрузка по id не дала нового SELECT (всё ещё 1)")
                    .isEqualTo(1);

            Product b = em.createQuery("select p from Product p where p.id = :id", Product.class)
                    .setParameter("id", p.getId())
                    .getSingleResult();
            assertThat(b)
                    .as("JPQL-запрос тоже возвращает инстанцию из PC, а не новую")
                    .isSameAs(a);
            assertThat(stats().getPrepareStatementCount())
                    .as("JPQL-запрос сущность выполняет реальный SELECT (итого 2), но ссылку берёт из PC")
                    .isEqualTo(2);
            return null;
        });
    }
}
