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
 * Тема 28, задание 04 (4/10). Rollback и dirty checking: при
 * откате транзакции Hibernate НЕ выполняет flush — dirty-сущность
 * вместе со своим snapshot выкидывается из persistence context, и
 * UPDATE не выполняется вовсе (в перехваченном SQL — только SELECT
 * загрузки). Изменение, однако, «есть» в памяти у инстанции.
 *
 * Контракт задания: метод
 *   BigDecimal rolledBackDirtyChange(Long productId, BigDecimal newPrice)
 * — одна транзакция: em.find, сеттер price,
 * status.setRollbackOnly() (без исключения наружу); возврат цены
 * в памяти.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
 */
@SpringBootTest
class TASK04Test {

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
    void rollbackDiscardsDirtyUpdate() {
        Long id = seedProduct("T28-04 Widget", new BigDecimal("10.00"), 5);
        BigDecimal newPrice = new BigDecimal("99.00");

        BigDecimal[] box = new BigDecimal[1];
        List<String> sql = capture(() -> box[0] = TaskTestSupport.invoke(requireService(),
                "rolledBackDirtyChange",
                new Class<?>[]{Long.class, BigDecimal.class},
                id, newPrice));
        BigDecimal inMemory = box[0];

        assertThat(inMemory)
                .as("инстанс в памяти «видит» своё изменение")
                .isEqualByComparingTo(newPrice);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("rollback не выполняет flush — dirty-UPDATE не записывается\n" + sql)
                .isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        assertThat(priceOf(id))
                .as("цена в БД не изменилась — откат")
                .isEqualByComparingTo("10.00");
    }
}
