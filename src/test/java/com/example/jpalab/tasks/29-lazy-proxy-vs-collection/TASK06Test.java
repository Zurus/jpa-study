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
 * Тема 29, задание 06. Первое использование LAZY-коллекции:
 * `category.getProducts().size()` инициализирует коллекцию —
 * ровно один SELECT строк коллекции (таблица `products`);
 * wasInitialized() становится true, и данные читаются уже из
 * памяти (в т.ч. на detached-сущности, без сессии).
 *
 * Контракт задания: метод сервиса
 *   Category touchProductsCollection(Long categoryId)
 * — одна транзакция: em.find(categoryId),
 * c.getProducts().size() (первое использование), commit, вернуть
 * сущность категории.
 *
 * Тест НЕ транзакционный: загрузочная транзакция — внутри метода
 * студента; подсчёт SQL — SqlCapture; состояние коллекции —
 * флагом wasInitialized().
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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
    void firstCollectionAccessInitializesWithSelect() {
        Long[] ids = seed("T29-06 CAT", 2);
        Long categoryId = ids[0];

        Category c;
        SqlCapture.start();
        try {
            c = TaskTestSupport.invoke(requireService(),
                    "touchProductsCollection", new Class<?>[]{Long.class}, categoryId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(c).as("метод возвращает категорию").isNotNull();
        assertThat(selects(sql, "categories"))
                .as("загрузка категории — один SELECT по таблице categories")
                .isEqualTo(1);
        assertThat(selects(sql, "products"))
                .as("первое использование коллекции инициализирует её: "
                        + "ровно один SELECT строк коллекции")
                .isEqualTo(1);
        assertThat(sql.size())
                .as("в транзакции — только загрузка родителя и инициализация коллекции")
                .isEqualTo(2);
        assertThat(((PersistentCollection<?>) c.getProducts()).wasInitialized())
                .as("после первого использования коллекция ИНИЦИАЛИЗИРОВАНА")
                .isTrue();
        assertThat(c.getProducts().size())
                .as("инициализированная коллекция читается из памяти — размер "
                        + "совпадает с числом товаров категории в БД")
                .isEqualTo(2);
    }
}
