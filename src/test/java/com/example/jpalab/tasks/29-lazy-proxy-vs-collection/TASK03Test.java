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
 * Тема 29, задание 03. em.getReference(): SELECT по строке НЕ
 * выполняется — возвращается неинициализированный прокси;
 * инициализация (ровно один SELECT по таблице `products`)
 * происходит только при ПЕРВОМ обращении к свойству прокси.
 * Если бы getReference() сам читал строку, в перехваченном SQL
 * было бы два SELECT (за getReference + за инициализацию).
 *
 * Контракт задания: метод сервиса
 *   Object[] getReferenceDefersSelect(Long productId)
 * — одна транзакция: proxy = em.getReference(Product.class,
 * productId); записать, неинициализирован ли прокси сразу после
 * getReference(); затем первое использование
 * ((Product) proxy).getName(); commit; вернуть
 * {неинициализированПослеGetReference, имя}.
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние прокси — флагом Hibernate.
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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
    void getReferenceExecutesNoSelectBeforeFirstAccess() {
        Long[] ids = seed("T29-03 CAT", 1);
        Long productId = ids[1];

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "getReferenceDefersSelect", new Class<?>[]{Long.class}, productId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт").isNotNull();
        assertThat(selects(sql, "products"))
                .as("getReference() не выполняет SELECT: единственный SELECT по "
                        + "products — инициализация при чтении имени (если бы "
                        + "getReference() читал строку, было бы два)")
                .isEqualTo(1);
        assertThat(selects(sql, "categories"))
                .as("категория товара в этом сценарии не читается")
                .isEqualTo(0);
        assertThat(sql.size())
                .as("в транзакции — ровно один SELECT (инициализация прокси)")
                .isEqualTo(1);
        assertThat((Boolean) r[0])
                .as("сразу после getReference() прокси НЕИНИЦИАЛИЗИРОВАН")
                .isTrue();
        assertThat((String) r[1])
                .as("первое обращение к свойству возвращает данные строки")
                .isEqualTo("T29-03 CAT P0");
    }
}
