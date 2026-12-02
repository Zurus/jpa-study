package com.example.jpalab.tasks.t24;

import com.example.jpalab.entity.Category;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 24, задание 02. Повторное обращение к уже инициализированной
 * LAZY-коллекции: первый SELECT выполняется при первом обращении,
 * второе обращение — без SQL (данные уже в памяти, та же коллекция).
 *
 * Контракт задания: метод сервиса
 *   List&lt;String&gt; touchCollectionTwice(Long categoryId)
 * в одной транзакции загружает Category, дважды обращается к коллекции
 * products и возвращает имена товаров в порядке коллекции.
 *
 * Тест НЕ транзакционный; SQL-окно — вокруг вызова метода (внутри
 * у метода собственная транзакция через TransactionTemplate).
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
            return applicationContext.getBean("collectionBehaviorService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'collectionBehaviorService'. Создайте @Service "
                    + "com.example.jpalab.service.CollectionBehaviorService в src/main/java.", e);
        }
    }

    private Statistics stats() {
        return em.unwrap(Session.class).getSessionFactory().getStatistics();
    }

    private Long[] seedCat(String name, int n) {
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
            categoryRepository.save(c);
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            c.getProducts().forEach(p -> ids.add(p.getId()));
            return ids.toArray(new Long[0]);
        });
    }

    @Test
    @SuppressWarnings("unchecked")
    void secondAccessToInitializedCollectionIsFree() {
        Long[] ids = seedCat("T24-02 CAT", 3);

        stats().clear();
        List<String> names = TaskTestSupport.invoke(requireService(),
                "touchCollectionTwice", new Class<?>[]{Long.class}, ids[0]);
        assertThat(names)
                .as("метод возвращает имена товаров в порядке коллекции")
                .containsExactly("T24-02 CAT P0", "T24-02 CAT P1", "T24-02 CAT P2");

        assertThat(stats().getPrepareStatementCount())
                .as("find категории (1) + первое обращение к LAZY-коллекции (1) = 2 SQL; "
                        + "второе обращение к той же коллекции не выполняет SELECT")
                .isEqualTo(2);
    }
}
