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
 * Тема 28, задание 01 (1/10). Snapshot и dirty checking: при flush
 * текущее состояние managed-сущности сравнивается с snapshot,
 * снятым в момент загрузки. Сравнение — на СУЩНОСТЬ: сколько бы
 * полей ни было изменено, в ActionQueue ставится один
 * EntityUpdateAction — ровно один UPDATE строки.
 *
 * Контракт задания: сервис DirtyCheckingService (бин
 * 'dirtyCheckingService'), метод
 *   Object[] changeTwoFields(Long productId, BigDecimal newPrice, int newStock)
 * — одна транзакция: em.find, сеттеры price и stockQuantity (БЕЗ
 * save), commit; возврат {price, stockQuantity} из памяти.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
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
    void twoDirtyFieldsProduceSingleUpdate() {
        Long id = seedProduct("T28-01 Widget", new BigDecimal("10.00"), 5);
        BigDecimal newPrice = new BigDecimal("20.00");
        int newStock = 9;

        Object[] rbox = new Object[1];
        List<String> sql = capture(() -> rbox[0] = TaskTestSupport.invoke(requireService(),
                "changeTwoFields",
                new Class<?>[]{Long.class, BigDecimal.class, int.class},
                id, newPrice, newStock));
        Object[] r = (Object[]) rbox[0];

        assertThat((BigDecimal) r[0]).as("цена в памяти у managed-инстанции").isEqualByComparingTo(newPrice);
        assertThat((Integer) r[1]).as("остаток в памяти у managed-инстанции").isEqualTo(newStock);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("два dirty-поля дают ОДИН UPDATE на сущность, а не на поле\n" + sql)
                .isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        Object[] row = rowOf(id);
        assertThat((BigDecimal) row[0]).as("новая цена зафиксирована в БД").isEqualByComparingTo(newPrice);
        assertThat((Integer) row[1]).as("новый остаток зафиксирован в БД").isEqualTo(newStock);
    }
}
