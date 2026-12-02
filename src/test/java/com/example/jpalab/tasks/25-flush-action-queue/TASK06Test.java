package com.example.jpalab.tasks.t25;

import com.example.jpalab.entity.Category;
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

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 25, задание 06. Добавление нового товара в существующую категорию:
 * двунаправленное обновление (@ManyToOne + @OneToMany), persist ребёнка.
 * В ActionQueue — EntityInsertAction товара: ровно один INSERT с уже
 * выставленным FK, UPDATE быть не должно (FK вставляется сразу,
 * а не «добирается» отдельным UPDATE).
 *
 * Контракт задания: метод сервиса
 *   Product addProductToCategory(String categoryName, String productName)
 * в одной транзакции: em.find по имени категории (CategoryRepository
 * по имени или JPQL), создаёт Product (price 50.00, stockQuantity 3)
 * и связывает с обеих сторон: p.setCategory(c); c.getProducts().add(p);
 * persist; возвращает товар.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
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

    private Long seedEmptyCat(String name) {
        return tx.execute(status -> categoryRepository
                .save(Category.builder().name(name).build()).getId());
    }

    private Long categoryOf(Long productId) {
        return tx.execute(status -> (Long) em.createNativeQuery(
                "select category_id from products where id = :id")
                .setParameter("id", productId).getSingleResult());
    }

    private int countProducts(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where category_id = :id")
                .setParameter("id", catId).getSingleResult()).intValue());
    }

    @Test
    void addedProductInsertedWithForeignKey() {
        Long catId = seedEmptyCat("T25-06 CAT");

        Product[] pbox = new Product[1];
        List<String> sql = capture(() -> pbox[0] = TaskTestSupport.invoke(requireService(),
                "addProductToCategory",
                new Class<?>[]{String.class, String.class},
                "T25-06 CAT", "T25-06 NEW"));
        Product p = pbox[0];

        assertThat(p).as("метод возвращает созданный товар").isNotNull();
        assertThat(p.getId()).as("товар persist-ся").isNotNull();

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("ровно один INSERT товара (EntityInsertAction)\n" + sql)
                .isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("UPDATE не нужен: FK вставляется сразу при INSERT")
                .isZero();

        assertThat(categoryOf(p.getId()))
                .as("FK нового товара указывает на существующую категорию")
                .isEqualTo(catId);
        assertThat(countProducts(catId)).isEqualTo(1);
    }
}
