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
 * Тема 28, задание 10 (10/10). Ловушка: два изменения с
 * промежуточным flush. Первый flush прописывает UPDATE и обновляет
 * snapshot до продёрнутого состояния; native-SELECT в той же
 * транзакции уже видит первую цену. Второе изменение — новая
 * разница относительно НОВОГО snapshot — даёт второй UPDATE.
 * Итоговое состояние БД после commit — вторая цена.
 *
 * Контракт задания: метод
 *   Object[] doubleChangeWithIntermediateFlush(Long productId, BigDecimal firstPrice, BigDecimal secondPrice)
 * — одна транзакция: em.find; setPrice(firstPrice); em.flush();
 * native-чтение цены; setPrice(secondPrice); commit; возврат
 * {ценаИзБДПослеПервогоFlush, ценаВПамяти}.
 *
 * До реализации тест красный: бина 'dirtyCheckingService' нет.
 */
@SpringBootTest
class TASK10Test {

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
    void intermediateFlushResnapshotsState() {
        Long id = seedProduct("T28-10 Widget", new BigDecimal("10.00"), 5);
        BigDecimal first = new BigDecimal("20.00");
        BigDecimal second = new BigDecimal("30.00");

        Object[] rbox = new Object[1];
        List<String> sql = capture(() -> rbox[0] = TaskTestSupport.invoke(requireService(),
                "doubleChangeWithIntermediateFlush",
                new Class<?>[]{Long.class, BigDecimal.class, BigDecimal.class},
                id, first, second));
        Object[] r = (Object[]) rbox[0];

        assertThat((BigDecimal) r[0])
                .as("после первого flush БД в пределах транзакции уже видит первую цену")
                .isEqualByComparingTo(first);
        assertThat((BigDecimal) r[1])
                .as("в памяти — вторая цена")
                .isEqualByComparingTo(second);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("два dirty-состояния — два UPDATE: snapshot обновляется каждым flush\n" + sql)
                .isEqualTo(2);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно").isZero();

        assertThat(priceOf(id))
                .as("итоговое состояние БД — вторая цена")
                .isEqualByComparingTo(second);
    }
}
