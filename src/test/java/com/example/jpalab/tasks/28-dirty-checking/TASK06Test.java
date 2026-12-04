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
 * Тема 28, задание 06 (6/10). flush, потом clear: явный em.flush()
 * выполняет сравнение «текущее состояние vs snapshot» и прописывает
 * UPDATE ещё до em.clear(). Последующий clear сбрасывает только
 * persistence context — уже записанный UPDATE он не отменяет, и
 * значение фиксируется в БД вместе с commit.
 *
 * Контракт задания: метод
 *   BigDecimal flushedThenClearedChange(Long productId, BigDecimal newPrice)
 * — одна транзакция: em.find, сеттер price, em.flush(), em.clear(),
 * commit; возврат цены в памяти.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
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

    /** Нейтивная цена товара (мимо L1-кэша). */
    private BigDecimal priceOf(Long productId) {
        return tx.execute(status -> (BigDecimal) em.createNativeQuery(
                        "select price from products where id = :id")
                .setParameter("id", productId).getSingleResult());
    }

    @Test
    void flushBeforeClearKeepsUpdatePersisted() {
        Long id = seedProduct("T28-06 Widget", new BigDecimal("10.00"), 5);
        BigDecimal newPrice = new BigDecimal("99.00");

        BigDecimal[] box = new BigDecimal[1];
        List<String> sql = capture(() -> box[0] = TaskTestSupport.invoke(requireService(),
                "flushedThenClearedChange",
                new Class<?>[]{Long.class, BigDecimal.class},
                id, newPrice));
        BigDecimal inMemory = box[0];

        assertThat(inMemory)
                .as("изменение в памяти осталось (инстанс detached после clear)")
                .isEqualByComparingTo(newPrice);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("flush выполнил UPDATE до clear — ровно один\n" + sql)
                .isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        assertThat(priceOf(id))
                .as("цена закоммичена: последующий clear UPDATE не отменяет")
                .isEqualByComparingTo(newPrice);
    }
}
