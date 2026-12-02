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
 * Тема 24, задание 10. Ловушка: изменение коллекции у DETACHED-сущности
 * не сохраняется. Добавление элемента в коллекцию оторванной Category
 * в новой транзакции не выполняет НИ ОДНОГО SQL (Hibernate не следит за
 * оторванными коллекциями), в памяти элемент появляется, а в БД изменений
 * нет — без merge/flush данные теряются молча.
 *
 * Контракт задания: метод сервиса
 *   DetachedModificationReport modifyDetachedCollection(Long categoryId, String addedProductName)
 * (1) во внутренней транзакции находит Category и инициализирует её
 * коллекцию (size); (2) в НОВОЙ транзакции добавляет transient Product
 * в коллекцию оторванной сущности, замеряет SQL и размер в памяти;
 * (3) нейтивно (мимо L1-кэша) считает товары категории в БД; возвращает
 * com.example.jpalab.dto.DetachedModificationReport
 * (int sqlInModificationTx, int inMemorySize, int dbCountAfterCommit).
 */
@SpringBootTest
class TASK10Test {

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

    private static Object accessor(Object record, String name) {
        try {
            return record.getClass().getMethod(name).invoke(record);
        } catch (Exception e) {
            throw new AssertionError("У возвращённого отчёта нет аксессора " + name
                    + " (проверьте компоненты record com.example.jpalab.dto.DetachedModificationReport)", e);
        }
    }

    @Test
    void detachedCollectionModificationTrap() {
        Long[] ids = seedCat("T24-10 CAT", 2);

        Object report = TaskTestSupport.invoke(requireService(),
                "modifyDetachedCollection", new Class<?>[]{Long.class, String.class},
                ids[0], "T24-10 GHOST");
        assertThat(report).as("метод возвращает отчёт DetachedModificationReport").isNotNull();

        assertThat(accessor(report, "sqlInModificationTx"))
                .as("изменение коллекции DETACHED-сущности в новой транзакции "
                        + "не выполняет ни одного SQL — Hibernate за ней не следит")
                .isEqualTo(0);
        assertThat(accessor(report, "inMemorySize"))
                .as("в памяти элемент добавился: 2 + 1")
                .isEqualTo(3);
        assertThat(accessor(report, "dbCountAfterCommit"))
                .as("в БД изменений нет (нейтивный count): без merge/flush "
                        + "модификация оторванной коллекции теряется молча")
                .isEqualTo(2);
    }
}
