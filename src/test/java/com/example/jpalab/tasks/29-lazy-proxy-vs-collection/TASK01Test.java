package com.example.jpalab.tasks.t29;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.proxy.HibernateProxy;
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
 * Тема 29, задание 01. Загрузка Product с LAZY @ManyToOne: при
 * `em.find(Product.class, id)` строка категории НЕ читается —
 * Hibernate создаёт LAZY-прокси по внешнему ключу, поэтому в
 * перехваченном SQL ровно один SELECT по таблице `products` и ни
 * одного SELECT по таблице `categories`; у возвращённого товара
 * `getCategory()` — неинициализированный прокси Hibernate.
 *
 * Контракт задания (см.
 * tasks/29-lazy-proxy-vs-collection/README.md): сервис
 * com.example.jpalab.service.LazyLoadingService (бин
 * 'lazyLoadingService'), метод
 *   Product loadProductWithLazyCategory(Long productId)
 * — одна транзакция: em.find(productId), к категории не
 * обращаться, commit, вернуть сущность.
 *
 * Тест НЕ транзакционный: загрузочная транзакция — внутри метода
 * студента; подсчёт SQL — SqlCapture (по таблице); состояние
 * прокси — флагом Hibernate (getHibernateLazyInitializer().
 * isUninitialized()).
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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

    private static boolean isUninitializedProxy(Object value) {
        return value instanceof HibernateProxy hp
                && hp.getHibernateLazyInitializer().isUninitialized();
    }

    @Test
    void loadingProductDoesNotLoadCategory() {
        Long[] ids = seed("T29-01 CAT", 1);
        Long productId = ids[1];

        Product p;
        SqlCapture.start();
        try {
            p = TaskTestSupport.invoke(requireService(),
                    "loadProductWithLazyCategory", new Class<?>[]{Long.class}, productId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(p).as("метод возвращает загруженный товар").isNotNull();
        assertThat(p.getId()).as("id возвращённого товара").isEqualTo(productId);
        assertThat(selects(sql, "products"))
                .as("загрузка товара — ровно один SELECT по таблице products")
                .isEqualTo(1);
        assertThat(selects(sql, "categories"))
                .as("@ManyToOne(fetch = LAZY): при загрузке товара строка категории "
                        + "НЕ читается — SELECT по таблице categories должен отсутствовать")
                .isEqualTo(0);
        assertThat(sql.size())
                .as("во всей транзакции — только SELECT самого товара")
                .isEqualTo(1);
        assertThat(p.getCategory())
                .as("product.getCategory() — LAZY-заместитель (прокси Hibernate)")
                .isInstanceOf(HibernateProxy.class);
        assertThat(isUninitializedProxy(p.getCategory()))
                .as("прокси после загрузки товара неинициализирован — "
                        + "строка категории ещё не читалась")
                .isTrue();
    }
}
