package com.example.jpalab.tasks.t25;

import com.example.jpalab.entity.Product;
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
 * Тема 25, задание 01. Порядок INSERT-ов при создании родителя и ребёнка:
 * product ссылается на category через FK, поэтому ActionQueue обязан
 * выполнить INSERT категории РАНЬШЕ INSERT товара.
 *
 * Контракт задания (см. tasks/25-flush-action-queue/README.md):
 * сервис com.example.jpalab.service.ActionQueueService, метод
 *   Product createCategoryWithProduct(String categoryName, String productName)
 * в одной транзакции создаёт Category и Product (price 100.00,
 * stockQuantity 5), связывает их с обеих сторон и persist-ит.
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * порядок SQL — SqlCapture (StatementInspector).
 * До реализации тест красный: бина 'actionQueueService' нет.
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
            return applicationContext.getBean("actionQueueService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'actionQueueService'. Создайте @Service "
                    + "com.example.jpalab.service.ActionQueueService в src/main/java.", e);
        }
    }

    /** Перехватывает SQL вокруг вызова и возвращает список выражений. */
    private List<String> capture(Runnable action) {
        SqlCapture.start();
        try {
            action.run();
        } finally {
            SqlCapture.stop();
        }
        return SqlCapture.statements();
    }

    /** Нейтивное (мимо L1-кэша) id категории по имени. */
    private Long categoryIdByName(String name) {
        return tx.execute(status -> (Long) em.createNativeQuery(
                "select id from categories where name = :n").setParameter("n", name).getSingleResult());
    }

    /** Нейтивный FK товара. */
    private Long categoryOf(Long productId) {
        return tx.execute(status -> (Long) em.createNativeQuery(
                "select category_id from products where id = :id").setParameter("id", productId).getSingleResult());
    }

    @Test
    void parentInsertBeforeChildInsert() {
        Product[] pbox = new Product[1];
        List<String> sql = capture(() -> pbox[0] = TaskTestSupport.invoke(requireService(),
                "createCategoryWithProduct",
                new Class<?>[]{String.class, String.class},
                "T25-01 CAT", "T25-01 P"));
        Product p = pbox[0];
        assertThat(p).as("метод возвращает созданный Product").isNotNull();

        assertThat(p.getName()).isEqualTo("T25-01 P");
        assertThat(p.getId()).as("товар persist-ся (id присвоен)").isNotNull();

        int insCat = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.INSERT_CATEGORIES);
        int insProd = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.INSERT_PRODUCTS);
        assertThat(insCat).as("выполнен INSERT категории\n" + sql).isNotNegative();
        assertThat(insProd).as("выполнен INSERT товара\n" + sql).isNotNegative();
        assertThat(insCat)
                .as("INSERT категории обязан выполниться РАНЬШЕ INSERT товара "
                        + "(FK product.category_id -> categories.id)")
                .isLessThan(insProd);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_CATEGORIES))
                .as("ровно одна новая категория").isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("ровно один новый товар").isEqualTo(1);

        Long catId = categoryIdByName("T25-01 CAT");
        assertThat(catId).as("категория создана в БД").isNotNull();
        assertThat(categoryOf(p.getId()))
                .as("в БД FK нового товара указывает на созданную категорию")
                .isEqualTo(catId);
    }
}
