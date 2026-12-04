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
 * Тема 28, задание 02 (2/10). Detached-инстанс без merge: после
 * commit транзакции, которая загрузила инстанс, его snapshot
 * принадлежит уже закрытому persistence context. Изменение полей
 * такой инстанции — чистая память: ни один flush не сравнит её
 * состояние ни с каким snapshot, UPDATE не выполняется, БД не
 * трогается.
 *
 * Контракт задания: метод
 *   BigDecimal detachedChangeWithoutMerge(Long productId, BigDecimal newPrice)
 * — tx1: em.find (инстанс detached после commit); сеттер price на
 * detached-инстанции (БЕЗ merge/save); tx2: пустой commit; возврат
 * цены в памяти.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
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
    void detachedChangeWithoutMergeLeavesDatabaseUntouched() {
        Long id = seedProduct("T28-02 Widget", new BigDecimal("10.00"), 5);
        BigDecimal newPrice = new BigDecimal("99.00");

        BigDecimal[] box = new BigDecimal[1];
        List<String> sql = capture(() -> box[0] = TaskTestSupport.invoke(requireService(),
                "detachedChangeWithoutMerge",
                new Class<?>[]{Long.class, BigDecimal.class},
                id, newPrice));
        BigDecimal inMemory = box[0];

        assertThat(inMemory)
                .as("изменение в памяти совершилось: инстанс хранит новую цену")
                .isEqualByComparingTo(newPrice);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("detached-инстанс без merge не даёт UPDATE — snapshot не к кому приложить\n" + sql)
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
