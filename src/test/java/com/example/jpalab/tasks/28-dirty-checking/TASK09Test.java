package com.example.jpalab.tasks.t28;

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
 * Тема 28, задание 09 (9/10). Сеттер с тем же значением: dirty
 * checking сравнивает ЗНАЧЕНИЯ полей с snapshot, а не отслеживает
 * вызовы сеттеров. setPrice(текущееЗначение) — «изменение», после
 * которого текущее состояние равно snapshot: разницы нет,
 * EntityUpdateAction не ставится, UPDATE не выполняется, строка в
 * БД не трогается.
 *
 * Контракт задания: метод
 *   BigDecimal writeBackCurrentValue(Long productId)
 * — одна транзакция: em.find, setPrice с тем же значением, что
 * загружено из БД, commit; возврат цены.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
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
            return applicationContext.getBean("dirtyCheckingService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'dirtyCheckingService'. Создайте @Service "
                    + "com.example.jpalab.service.DirtyCheckingService в src/main/java.", e);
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

    private Long seedProduct(String name, BigDecimal price, int stock) {
        return tx.execute(status -> productRepository.save(
                Product.builder().name(name).price(price).stockQuantity(stock).build()).getId());
    }

    /** Нейтивная строка товара (мимо L1-кэша): [price, stockQuantity]. */
    private Object[] rowOf(Long productId) {
        return tx.execute(status -> (Object[]) em.createNativeQuery(
                        "select price, stock_quantity from products where id = :id")
                .setParameter("id", productId).getSingleResult());
    }

    @Test
    void sameValueAsSnapshotProducesNoUpdate() {
        Long id = seedProduct("T28-09 Widget", new BigDecimal("10.00"), 7);

        BigDecimal[] box = new BigDecimal[1];
        List<String> sql = capture(() -> box[0] = TaskTestSupport.invoke(requireService(),
                "writeBackCurrentValue",
                new Class<?>[]{Long.class},
                id));
        BigDecimal returned = box[0];

        assertThat(returned)
                .as("сеттер вызван, цена не изменилась")
                .isEqualByComparingTo("10.00");

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("текущее состояние равно snapshot — разницы нет, UPDATE не выполняется\n" + sql)
                .isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        Object[] row = rowOf(id);
        assertThat((BigDecimal) row[0]).as("цена в БД не изменилась").isEqualByComparingTo("10.00");
        assertThat((Integer) row[1]).as("остаток в БД не изменился").isEqualTo(7);
    }
}
