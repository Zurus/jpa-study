package com.example.jpalab.tasks.t29;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.collection.spi.PersistentCollection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 29, задание 05. Загрузка Category с LAZY @OneToMany: при
 * `em.find(Category.class, id)` строки коллекции НЕ читаются —
 * возвращается НЕИНИЦИАЛИЗОВАННАЯ обёртка
 * (org.hibernate.collection.spi.PersistentCollection,
 * wasInitialized() == false); в перехваченном SQL ровно один
 * SELECT по таблице `categories` и ни одного по таблице
 * `products`.
 *
 * Контракт задания: метод сервиса
 *   Category loadCategoryWithLazyProducts(Long categoryId)
 * — одна транзакция: em.find(categoryId), к коллекции products
 * не обращаться, commit, вернуть сущность.
 *
 * Тест НЕ транзакционный: загрузочная транзакция — внутри метода
 * студента; подсчёт SQL — SqlCapture; состояние коллекции —
 * флагом wasInitialized(). Тест НЕ обращается к коллекции
 * (size() на неинициализированной detached-коллекции бросил бы
 * исключение — это сценарий задания 09).
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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
            return applicationContext.getBean("lazyLoadingService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'lazyLoadingService'. Создайте @Service "
                    + "com.example.jpalab.service.LazyLoadingService в src/main/java.", e);
        }
    }

    /** Сид: категория + n товаров. Возвращает [catId, pId0, ...]. */
    private Long[] seed(String name, int n) {
        return tx.execute(status -> {
            Category c = Category.builder().name(name).build();
            for (int i = 0; i < n; i++) {
                Product p = Product.builder()
                        .name(name + " P" + i)
                        .price(BigDecimal.ONE)
                        .stockQuantity(1)
                        .category(c)
                        .build();
                c.getProducts().add(p);
            }
            categoryRepository.save(c); // cascade PERSIST детей
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            c.getProducts().forEach(p -> ids.add(p.getId()));
            return ids.toArray(new Long[0]);
        });
    }

    private static long selects(List<String> sql, String table) {
        return sql.stream()
                .filter(q -> q.toLowerCase().contains(" from " + table + " "))
                .count();
    }

    @Test
    void loadingCategoryDoesNotLoadProductsCollection() {
        Long[] ids = seed("T29-05 CAT", 2);
        Long categoryId = ids[0];

        Category c;
        SqlCapture.start();
        try {
            c = TaskTestSupport.invoke(requireService(),
                    "loadCategoryWithLazyProducts", new Class<?>[]{Long.class}, categoryId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(c).as("метод возвращает загруженную категорию").isNotNull();
        assertThat(c.getId()).as("id возвращённой категории").isEqualTo(categoryId);
        assertThat(selects(sql, "categories"))
                .as("загрузка категории — ровно один SELECT по таблице categories")
                .isEqualTo(1);
        assertThat(selects(sql, "products"))
                .as("fetch = LAZY: при загрузке категории строки коллекции НЕ читаются — "
                        + "SELECT по таблице products должен отсутствовать")
                .isEqualTo(0);
        assertThat(sql.size())
                .as("во всей транзакции — только SELECT самой категории")
                .isEqualTo(1);
        assertThat(c.getProducts())
                .as("category.getProducts() — LAZY-обёртка Hibernate")
                .isInstanceOf(PersistentCollection.class);
        assertThat(((PersistentCollection<?>) c.getProducts()).wasInitialized())
                .as("коллекция после загрузки родителя НЕИНИЦИАЛИЗИРОВАНА")
                .isFalse();
    }
}
