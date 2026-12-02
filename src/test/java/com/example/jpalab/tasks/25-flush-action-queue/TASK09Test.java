package com.example.jpalab.tasks.t25;

import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.SqlOrderSupport;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 25, задание 09. Cascade persist: ОДИН persist категории
 * (cascade = ALL на Category.products) тащит и товар — в ActionQueue
 * встают два EntityInsertAction, и порядок тот же, что и при явном
 * persist родителя и ребёнка: INSERT категории раньше INSERT товара,
 * иначе INSERT товара не сможет выставить FK.
 *
 * Контракт задания: метод сервиса
 *   Long saveCategoryWithNewProduct(String categoryName, String productName)
 * в одной транзакции собирает Category + Product (price 200.00,
 * stockQuantity 10), связывает с обеих сторон и делает ОДИН
 * persist категории; возвращает id категории.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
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
            return applicationContext.getBean("actionQueueService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'actionQueueService'. Создайте @Service "
                    + "com.example.jpalab.service.ActionQueueService в src/main/java.", e);
        }
    }

    private List<String> capture(Runnable action) {
        SqlCapture.start();
        try {
            action.run();
        } finally {
            SqlCapture.stop();
        }
        return SqlCapture.statements();
    }

    private int countProducts(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where category_id = :id")
                .setParameter("id", catId).getSingleResult()).intValue());
    }

    @Test
    void cascadePersistKeepsParentBeforeChild() {
        Long[] cbox = new Long[1];
        List<String> sql = capture(() -> cbox[0] = TaskTestSupport.invoke(requireService(),
                "saveCategoryWithNewProduct",
                new Class<?>[]{String.class, String.class},
                "T25-09 CAT", "T25-09 P"));
        Long catId = cbox[0];

        assertThat(catId).as("метод возвращает id новой категории").isNotNull();

        int insCat = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.INSERT_CATEGORIES);
        int insProd = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.INSERT_PRODUCTS);
        assertThat(insCat)
                .as("один persist категории через cascade породил INSERT категории\n" + sql)
                .isNotNegative();
        assertThat(insProd)
                .as("товар вставлен cascade-персистом (EntityInsertAction)\n" + sql)
                .isNotNegative();
        assertThat(insCat)
                .as("даже при cascade порядок сохранён: родитель раньше ребёнка")
                .isLessThan(insProd);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_CATEGORIES))
                .isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .isEqualTo(1);

        assertThat(countProducts(catId))
                .as("в БД товар привязан к категории")
                .isEqualTo(1);
    }
}
