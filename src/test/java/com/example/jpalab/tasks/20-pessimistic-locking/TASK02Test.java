package com.example.jpalab.tasks.t20;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 20, задание 02. PESSIMISTIC_READ: чтение с блокировкой ждёт
 * незакоммиченную запись другой транзакции (строка «под» pending-UPDATE)
 * и после commit записи возвращает уже закоммиченное новое значение,
 * а не устаревший снимок.
 *
 * Контракт задания (см. tasks/20-pessimistic-locking/README.md):
 * метод репозитория com.example.jpalab.repository.ProductRepository
 *   Optional&lt;Product&gt; findByNamePessimisticRead(String name)
 * с блокировкой строки уровня PESSIMISTIC_READ.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у репозитория нет метода findByNamePessimisticRead.
 */
@SpringBootTest
class TASK02Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate tx;
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
        jdbc = new JdbcTemplate(dataSource);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("тест прерван", e);
        }
    }

    private Product seedProduct(String name, BigDecimal price, int stock) {
        return tx.execute(status -> {
            Product p = new Product();
            p.setName(name);
            p.setPrice(price);
            p.setStockQuantity(stock);
            return productRepository.save(p);
        });
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> {
            productRepository.deleteAll();
            categoryRepository.deleteAll();
        });
    }

    @Test
    void pessimisticReadWaitsForUncommittedWriter() throws InterruptedException {
        Product p = seedProduct("T20-02 P", new BigDecimal("10.00"), 10);

        AtomicReference<Object> bgResult = new AtomicReference<>();
        AtomicBoolean bgDone = new AtomicBoolean(false);
        Thread[] bgRef = new Thread[1];

        tx.execute(status -> {
            jdbc.update("update products set price = ? where id = ?",
                    new BigDecimal("20.00"), p.getId());

            Thread bg = new Thread(() -> {
                try {
                    bgResult.set(tx.execute(s2 -> TaskTestSupport.invoke(productRepository,
                            "findByNamePessimisticRead", new Class<?>[]{String.class}, "T20-02 P")));
                } catch (Throwable e) {
                    bgResult.set(e);
                } finally {
                    bgDone.set(true);
                }
            });
            bgRef[0] = bg;
            bg.start();
            sleep(700);
            assertThat(bgDone.get())
                    .as("чтение с блокировкой должно ждать незакоммиченную запись той же строки")
                    .isFalse();
            return null;
        });

        bgRef[0].join(10_000);
        assertThat(bgRef[0].isAlive()).as("после commit записи чтение завершилось").isFalse();
        assertThat(bgResult.get()).as("чтение с блокировкой не упало").isInstanceOf(Optional.class);
        Optional<Product> bgValue = (Optional<Product>) bgResult.get();
        assertThat(bgValue).isPresent();
        assertThat(bgValue.get().getPrice())
                .as("после ожидания читатель видит закоммиченное новое значение, а не старый снимок")
                .isEqualByComparingTo("20.00");
    }
}
