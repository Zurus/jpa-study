package com.example.jpalab.tasks.t29;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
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
 * Тема 29, задание 07. Повторное обращение к ИНИЦИАЛИЗИРОВАННОЙ
 * LAZY-коллекции: второе `size()` в том же persistence context
 * SQL не выполняет — данные уже в памяти обёртки; в перехваченном
 * списке ровно один SELECT по таблице `products` (первое
 * использование), а не два.
 *
 * Контракт задания: метод сервиса
 *   Object[] secondAccessToInitializedCollection(Long categoryId)
 * — одна транзакция: em.find(categoryId), затем ДВА
 * последовательных c.getProducts().size(); commit; вернуть
 * {размерПервый, размерВторой}.
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * подсчёт SQL — SqlCapture.
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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
    void secondAccessToInitializedCollectionExecutesNoSelect() {
        Long[] ids = seed("T29-07 CAT", 2);
        Long categoryId = ids[0];

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "secondAccessToInitializedCollection", new Class<?>[]{Long.class}, categoryId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт").isNotNull();
        assertThat(selects(sql, "categories"))
                .as("загрузка категории — один SELECT по таблице categories")
                .isEqualTo(1);
        assertThat(selects(sql, "products"))
                .as("второе обращение к ИНИЦИАЛИЗИРОВАННОЙ коллекции SELECT не "
                        + "выполняет: по таблице products ровно один SELECT "
                        + "(первое использование), а не два")
                .isEqualTo(1);
        assertThat(sql.size())
                .as("в транзакции — только загрузка родителя и одна инициализация")
                .isEqualTo(2);
        assertThat((Integer) r[0])
                .as("первое size() видит товары из БД")
                .isEqualTo(2);
        assertThat((Integer) r[1])
                .as("второе size() — те же данные, уже из памяти")
                .isEqualTo(2);
    }
}
