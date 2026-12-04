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
 * Тема 28, задание 08 (8/10). UPDATE дают только dirty-сущности:
 * snapshot и сравнение — сущностные. Загруженный, но не изменённый
 * товар к своему snapshot без разницы UPDATE не порождает. Тест
 * загружает в одну транзакцию три товара, два из которых меняются
 * сеттером, — ожидается ровно два UPDATE по products и изменение
 * цен только у «изменённых» строк в БД.
 *
 * Контракт задания: метод
 *   int changePrices(List<Long> productIds, BigDecimal newPrice)
 * — одна транзакция: для каждого id — em.find + сеттер price;
 * commit; возврат числа изменённых товаров.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
 */
@SpringBootTest
class TASK08Test {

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
    void onlyDirtyEntitiesProduceUpdates() {
        Long a = seedProduct("T28-08 A", new BigDecimal("10.00"), 1);
        Long b = seedProduct("T28-08 B", new BigDecimal("20.00"), 2);
        Long c = seedProduct("T28-08 C", new BigDecimal("30.00"), 3);
        BigDecimal newPrice = new BigDecimal("99.99");

        Integer[] box = new Integer[1];
        List<String> sql = capture(() -> box[0] = TaskTestSupport.invoke(requireService(),
                "changePrices",
                new Class<?>[]{List.class, BigDecimal.class},
                List.of(a, c), newPrice));
        int changed = box[0];

        assertThat(changed).as("число изменённых товаров").isEqualTo(2);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("2 dirty-сущности из 3 загруженных — ровно два UPDATE\n" + sql)
                .isEqualTo(2);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        assertThat(priceOf(a)).as("цена первого товара обновлена").isEqualByComparingTo(newPrice);
        assertThat(priceOf(c)).as("цена третьего товара обновлена").isEqualByComparingTo(newPrice);
        assertThat(priceOf(b))
                .as("второй товар не изменялся — его UPDATE нет, цена прежняя")
                .isEqualByComparingTo("20.00");
    }
}
