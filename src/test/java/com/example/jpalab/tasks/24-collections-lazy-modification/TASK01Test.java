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
 * Тема 24, задание 01. Фазы LAZY-загрузки коллекции @OneToMany:
 * при загрузке Category коллекция products НЕ загружается (SQL только
 * за саму категорию), а при первом обращении выполняет ровно один SELECT.
 *
 * Контракт задания (см. tasks/24-collections-lazy-modification/README.md):
 * сервис com.example.jpalab.service.CollectionBehaviorService, метод
 *   LazyLoadPhases lazyLoadPhases(Long categoryId)
 * возвращает отчёт com.example.jpalab.dto.LazyLoadPhases
 * (int sqlBeforeAccess, int collectionSize, int sqlAfterAccess).
 *
 * Тест НЕ транзакционный: границы транзакций — внутри сервиса
 * (TransactionTemplate); подсчёт SQL — Hibernate Statistics.
 * До реализации тест красный: бина 'collectionBehaviorService' нет.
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

    /** Сид: категория + n товаров. Возвращает [catId, pId0, ...]. */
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
            categoryRepository.save(c); // cascade PERSIST детей
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            c.getProducts().forEach(p -> ids.add(p.getId()));
            return ids.toArray(new Long[0]);
        });
    }

    private static Object accessor(Object record, String name) {
        try {
            return record.getClass().getMethod(name).invoke(record);
        } catch (Exception e) {
            throw new AssertionError("У возвращённого отчёта нет аксессора " + name
                    + " (проверьте компоненты record com.example.jpalab.dto.LazyLoadPhases)", e);
        }
    }

    @Test
    void lazyLoadPhasesOfOneToManyCollection() {
        Long[] ids = seedCat("T24-01 CAT", 2);

        Object report = TaskTestSupport.invoke(requireService(),
                "lazyLoadPhases", new Class<?>[]{Long.class}, ids[0]);
        assertThat(report).as("метод возвращает отчёт LazyLoadPhases").isNotNull();

        assertThat(accessor(report, "sqlBeforeAccess"))
                .as("после загрузки Category выполнена только её собственная SELECT: "
                        + "LAZY-коллекция при загрузке родителя НЕ загружается")
                .isEqualTo(1);
        assertThat(accessor(report, "collectionSize"))
                .as("первое обращение к коллекции возвращает данные")
                .isEqualTo(2);
        assertThat(accessor(report, "sqlAfterAccess"))
                .as("первое обращение к LAZY-коллекции выполняет ровно один SELECT "
                        + "(1 за категорию + 1 за коллекцию)")
                .isEqualTo(2);
    }
}
