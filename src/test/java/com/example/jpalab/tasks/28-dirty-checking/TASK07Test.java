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
 * Тема 28, задание 07 (7/10). readOnly-транзакция и dirty
 * checking: в этом стеке (Hibernate 6 + Spring) readOnly —
 * подсказка, а не guard. Изменение поля managed-сущности в
 * readOnly-транзакции исключений не порождает, но dirty checking
 * отключён — UPDATE-выражение НЕ ВЫПОЛНЯЕТСЯ (в перехваченном SQL
 * его нет, а не «выполнен и откатился»), БД не меняется.
 *
 * Контракт задания: метод
 *   @Transactional(readOnly = true)
 *   BigDecimal readOnlyDirtyChange(Long productId, BigDecimal newPrice)
 * — метод сам является границей транзакции; em.find, сеттер
 * price, возврат цены в памяти.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
 */
@SpringBootTest
class TASK07Test {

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
    void readOnlyTransactionSkipsDirtyUpdate() {
        Long id = seedProduct("T28-07 Widget", new BigDecimal("10.00"), 5);
        BigDecimal newPrice = new BigDecimal("99.00");

        BigDecimal[] box = new BigDecimal[1];
        List<String> sql = capture(() -> box[0] = TaskTestSupport.invoke(requireService(),
                "readOnlyDirtyChange",
                new Class<?>[]{Long.class, BigDecimal.class},
                id, newPrice));
        BigDecimal inMemory = box[0];

        assertThat(inMemory)
                .as("изменение в памяти есть, исключений не было")
                .isEqualByComparingTo(newPrice);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("readOnly отключает dirty checking — UPDATE не выполняется вовсе\n" + sql)
                .isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        assertThat(priceOf(id))
                .as("цена в БД не изменилась")
                .isEqualByComparingTo("10.00");
    }
}
