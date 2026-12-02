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
 * Тема 24, задание 04. JOIN FETCH для @OneToMany: один запрос загружает
 * категории вместе с коллекциями — коллекции оказываются ЗАГРУЖЕННЫМИ:
 * доступ к ним после окончания транзакции не бросает исключений
 * (в отличие от plain findAll, где они оставались бы LAZY).
 *
 * Контракт задания: метод сервиса
 *   List&lt;Category&gt; categoriesWithProductsFetched(String namePrefix)
 * одной транзакцией (TransactionTemplate) выбирает категории, чьё имя
 * начинается с namePrefix, вместе с коллекцией products (1 запрос),
 * и возвращает список.
 */
@SpringBootTest
class TASK04Test {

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

    private int accessibleOutsideTx(List<Category> cats) {
        int ok = 0;
        for (Category c : cats) {
            try {
                c.getProducts().size();
                ok++;
            } catch (RuntimeException e) {
                // LazyInitializationException — коллекция не была загружена
            }
        }
        return ok;
    }

    @Test
    @SuppressWarnings("unchecked")
    void fetchJoinLoadsCollectionInOneQuery() {
        seedCat("T24-04 X0", 2);
        seedCat("T24-04 X1", 1);
        seedCat("T24-04 X2", 1);
        seedCat("T24-04 X3", 0);
        seedCat("T24-04 DECOY", 3);

        stats().clear();
        List<Category> cats = TaskTestSupport.invoke(requireService(),
                "categoriesWithProductsFetched", new Class<?>[]{String.class}, "T24-04 X");

        assertThat(stats().getPrepareStatementCount())
                .as("4 категории и 4 товара — ровно 1 запрос (fetch join), N+1 отсутствует")
                .isEqualTo(1);
        assertThat(cats)
                .as("декоя (имя не начинается с префикса) нет, пустая категория на месте")
                .hasSize(4);
        assertThat(cats.stream().map(Category::getName).sorted().toList())
                .containsExactly("T24-04 X0", "T24-04 X1", "T24-04 X2", "T24-04 X3");
        assertThat(accessibleOutsideTx(cats))
                .as("коллекции загружены тем же запросом: доступ к ним ВНЕ транзакции "
                        + "не бросает LazyInitializationException")
                .isEqualTo(4);
        assertThat(cats.stream().mapToInt(c -> c.getProducts().size()).sum())
                .as("данные коллекций на месте, у пустой категории — пусто")
                .isEqualTo(4);
    }
}
