package com.example.jpalab.tasks.t20;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ProductService;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 20, задание 07. Deadlock: две транзакции берут блокировки двух
 * строк в противоположном порядке (A: x→y, B: y→x) — цикл ожидания.
 * H2 определяет цикл (SQLState 40001) и жертвует одной из двух
 * транзакций — на границе Spring это
 * {@link CannotAcquireLockException}; вторая транзакция продолжает
 * работу и завершается. Какие данные — не меняются: обе транзакции
 * только блокируют строки, ничего не пишут.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у сервиса нет метода lockProduct.
 */
@SpringBootTest
class TASK07Test {

    private static final Class<?>[] LOCK_ARGS = {Long.class};

    @Autowired
    private ProductService productService;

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

    private static void awaitLatch(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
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
    void oppositeLockOrderKillsExactlyOneTransaction() throws InterruptedException {
        Product x = seedProduct("T20-07 X", new BigDecimal("10.00"), 1);
        Product y = seedProduct("T20-07 Y", new BigDecimal("20.00"), 2);

        AtomicReference<Object> bgResult = new AtomicReference<>();
        CountDownLatch mainHoldsX = new CountDownLatch(1);
        CountDownLatch bgHoldsY = new CountDownLatch(1);
        Thread bg = new Thread(() -> {
            awaitLatch(mainHoldsX);
            try {
                tx.execute(status -> {
                    TaskTestSupport.invoke(productService, "lockProduct", LOCK_ARGS, y.getId());
                    bgHoldsY.countDown();
                    TaskTestSupport.invoke(productService, "lockProduct", LOCK_ARGS, x.getId());
                    return null;
                });
                bgResult.set("ok");
            } catch (Throwable e) {
                bgResult.set(e);
            }
        });
        bg.start();

        Throwable mainError = null;
        try {
            tx.execute(status -> {
                TaskTestSupport.invoke(productService, "lockProduct", LOCK_ARGS, x.getId());
                mainHoldsX.countDown(); // теперь фон: y, затем x (встанет в ожидание)
                awaitLatch(bgHoldsY);
                sleep(300); // фон точно успел встать в ожидание x
                TaskTestSupport.invoke(productService, "lockProduct", LOCK_ARGS, y.getId());
                return null;
            });
        } catch (Throwable e) {
            mainError = e;
        }
        bg.join(15_000);

        boolean mainVictim = mainError instanceof CannotAcquireLockException;
        boolean bgVictim = bgResult.get() instanceof CannotAcquireLockException;
        assertThat(mainVictim ^ bgVictim)
                .as("H2 должен определить цикл ожидания и пожертвовать ровно одной транзакцией "
                        + "(CannotAcquireLockException, SQLState 40001); main=%s, bg=%s",
                        mainError, bgResult.get())
                .isTrue();
        if (!mainVictim) {
            assertThat(mainError).as("непожертвованная транзакция завершилась без исключения").isNull();
        }
        if (!bgVictim) {
            assertThat(bgResult.get()).as("непожертвованная транзакция завершилась без исключения").isEqualTo("ok");
        }
        assertThat(jdbc.queryForObject("select price from products where id = ?", BigDecimal.class, x.getId()))
                .as("данные не менялись (обе транзакции только блокировали строки)")
                .isEqualByComparingTo("10.00");
        assertThat(jdbc.queryForObject("select price from products where id = ?", BigDecimal.class, y.getId()))
                .isEqualByComparingTo("20.00");
    }
}
