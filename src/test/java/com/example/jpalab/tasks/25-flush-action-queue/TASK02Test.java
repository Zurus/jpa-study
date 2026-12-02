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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 25, задание 02. Dirty checking + flush: изменение поля managed
 * сущности БЕЗ save() при flush превращается в EntityUpdateAction —
 * ровно один UPDATE по строке товара.
 *
 * Контракт задания: метод сервиса
 *   BigDecimal changeManagedPrice(Long productId, BigDecimal newPrice)
 * в одной транзакции находит Product (em.find), меняет price сеттером
 * (БЕЗ repository.save) и возвращает новую цену.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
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

    /** Сид: категория + 1 товар. Возвращает [catId, pId]. */
    private Long[] seedOne(String prefix) {
        return tx.execute(status -> {
            Category c = Category.builder().name(prefix + " CAT").build();
            Product p = Product.builder()
                    .name(prefix + " P")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(c)
                    .build();
            c.getProducts().add(p);
            categoryRepository.save(c);
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            ids.add(p.getId());
            return ids.toArray(new Long[0]);
        });
    }

    /** Нейтивная цена товара (мимо L1-кэша). */
    private BigDecimal priceOf(Long productId) {
        return tx.execute(status -> (BigDecimal) em.createNativeQuery(
                "select price from products where id = :id").setParameter("id", productId).getSingleResult());
    }

    @Test
    void dirtyChangeCommittedByFlush() {
        Long[] ids = seedOne("T25-02");
        BigDecimal newPrice = new BigDecimal("42.42");

        BigDecimal[] rbox = new BigDecimal[1];
        List<String> sql = capture(() -> rbox[0] = TaskTestSupport.invoke(requireService(),
                "changeManagedPrice",
                new Class<?>[]{Long.class, BigDecimal.class},
                ids[1], newPrice));
        BigDecimal returned = rbox[0];

        assertThat(returned).as("метод возвращает новую цену").isEqualByComparingTo(newPrice);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("dirty-изменение managed-сущности при flush даёт ровно ОДИН UPDATE "
                        + "(EntityUpdateAction)\n" + sql)
                .isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        assertThat(priceOf(ids[1]))
                .as("новая цена зафиксирована в БД после commit")
                .isEqualByComparingTo(newPrice);
    }
}
