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
 * Тема 29, задание 02. Первый доступ к LAZY-прокси: обращение
 * `product.getCategory().getName()` инициализирует прокси —
 * Hibernate выполняет отложенный SELECT строки категории (ровно
 * один SELECT по таблице `categories`); прокси остаётся тем же
 * объектом, но становится инициализированным, и дальнейшее чтение
 * имени безопасно (даже на detached-сущности).
 *
 * Контракт задания: метод сервиса
 *   Product touchProxyAndGetCategory(Long productId)
 * — одна транзакция: em.find(productId),
 * p.getCategory().getName() (первое использование прокси), commit,
 * вернуть сущность товара.
 *
 * Тест НЕ транзакционный: загрузочная транзакция — внутри метода
 * студента; подсчёт SQL — SqlCapture; состояние прокси — флагом
 * Hibernate (getHibernateLazyInitializer().isUninitialized()).
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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
    void firstProxyAccessInitializesWithSelect() {
        Long[] ids = seed("T29-02 CAT", 1);
        Long productId = ids[1];

        Product p;
        SqlCapture.start();
        try {
            p = TaskTestSupport.invoke(requireService(),
                    "touchProxyAndGetCategory", new Class<?>[]{Long.class}, productId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(p).as("метод возвращает товар").isNotNull();
        assertThat(selects(sql, "products"))
                .as("загрузка товара — один SELECT по таблице products")
                .isEqualTo(1);
        assertThat(selects(sql, "categories"))
                .as("первый доступ к свойству прокси инициализирует его: "
                        + "ровно один SELECT строки категории")
                .isEqualTo(1);
        assertThat(sql.size())
                .as("в транзакции — только загрузка товара и инициализация прокси")
                .isEqualTo(2);
        assertThat(p.getCategory())
                .as("прокси остаётся тем же объектом и после инициализации")
                .isInstanceOf(HibernateProxy.class);
        assertThat(isUninitializedProxy(p.getCategory()))
                .as("после первого обращения прокси ИНИЦИАЛИЗИРОВАН")
                .isFalse();
        assertThat(p.getCategory().getName())
                .as("инициализированный прокси читается без сессии и без SQL — "
                        + "имя совпадает с БД")
                .isEqualTo("T29-02 CAT");
    }
}
