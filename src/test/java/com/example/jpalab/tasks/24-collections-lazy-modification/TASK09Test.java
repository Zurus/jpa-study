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
 * Тема 24, задание 09. Детерминированное восстановление: detached
 * Category с LAZY-коллекцией бросает LazyInitializationException;
 * em.merge в новой транзакции возвращает управляемый экземпляр, и в этом
 * стеке загрузка при merge выполняет ОДИН SELECT с left join на коллекцию
 * — после merge коллекция уже загружена, повторное обращение без SQL.
 *
 * Контракт задания: метод сервиса
 *   MergeRecoveryReport mergeDetachedAndRecover(Long categoryId)
 * (1) во внутренней транзакции находит Category, не касаясь коллекции;
 * (2) после её окончания обращается к коллекции и перехватывает LIE;
 * (3) в новой транзакции выполняет em.merge, замеряет SQL до и после
 * обращения к коллекции; возвращает com.example.jpalab.dto.MergeRecoveryReport
 * (String lieExceptionName, int mergeSql, int accessSql, int productCount).
 */
@SpringBootTest
class TASK09Test {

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
                    + " (проверьте компоненты record com.example.jpalab.dto.MergeRecoveryReport)", e);
        }
    }

    @Test
    void mergeRecoversDetachedCategory() {
        Long[] ids = seedCat("T24-09 CAT", 2);

        Object report = TaskTestSupport.invoke(requireService(),
                "mergeDetachedAndRecover", new Class<?>[]{Long.class}, ids[0]);
        assertThat(report).as("метод возвращает отчёт MergeRecoveryReport").isNotNull();

        assertThat(accessor(report, "lieExceptionName"))
                .as("detached-категория с LAZY-коллекцией: доступ вне транзакции "
                        + "бросает LazyInitializationException")
                .isEqualTo("LazyInitializationException");
        assertThat(accessor(report, "mergeSql"))
                .as("загрузка при merge — один SELECT с left join на коллекцию products")
                .isEqualTo(1);
        assertThat(accessor(report, "accessSql"))
                .as("после merge коллекция уже загружена: обращение к ней SQL не выполняет")
                .isEqualTo(0);
        assertThat(accessor(report, "productCount"))
                .as("данные коллекции у управляемого экземпляра на месте")
                .isEqualTo(2);
    }
}
