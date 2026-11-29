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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 20, задание 09. Контраст с оптимистичной блокировкой (тема 12).
 * Одна и та же ситуация — две транзакции одновременно «остаток + 1»:
 *
 * Сценарий A (без блокировки, наивный check-then-act из кода теста):
 * обе транзакции читают старое значение; вторая на commit натыкается на
 * версию из @Version (ObjectOptimisticLockingFailureException) — её
 * изменение потеряно: @Version лишь констатирует гонку постфактум.
 *
 * Сценарий B (студенский adjustStockLocked под PESSIMISTIC_WRITE):
 * вторая транзакция ждёт commit первой и применяет приращение уже к
 * актуальному остатку — оба приращения записаны, исключений нет.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у сервиса нет метода adjustStockLocked (сценарий B падает).
 */
@SpringBootTest
class TASK09Test {

    private static final Class<?>[] ADJUST_ARGS = {Long.class, int.class};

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

    private Product seedProduct(String name, BigDecimal price, int stock) {
        return tx.execute(status -> {
            Product p = new Product();
            p.setName(name);
            p.setPrice(price);
            p.setStockQuantity(stock);
            return productRepository.save(p);
        });
    }

    private int stock(Long id) {
        return jdbc.queryForObject("select stock_quantity from products where id = ?",
                Integer.class, id);
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> {
            productRepository.deleteAll();
            categoryRepository.deleteAll();
        });
    }

    @Test
    void lockedAdjustIsSerializedWhileNaiveLosesUpdate() throws InterruptedException {
        // Сценарий A: без блокировки — вторая запись теряется (версия из темы 12).
        Product naive = seedProduct("T20-09 NAIVE", new BigDecimal("10.00"), 10);
        AtomicReference<Object> naiveBg = new AtomicReference<>();
        Thread naiveBgThread = new Thread(() -> {
            try {
                naiveBg.set(tx.execute(status -> {
                    Product q = productRepository.findById(naive.getId()).orElseThrow();
                    q.setStockQuantity(q.getStockQuantity() + 1);
                    return q;
                }));
            } catch (Throwable e) {
                naiveBg.set(e);
            }
        });
        Throwable naiveMainError = null;
        try {
            tx.execute(status -> {
                Product p = productRepository.findById(naive.getId()).orElseThrow();
                naiveBgThread.start();
                sleep(700);
                p.setStockQuantity(p.getStockQuantity() + 1);
                return p;
            });
        } catch (Throwable e) {
            naiveMainError = e;
        }
        naiveBgThread.join(10_000);
        assertThat(naiveMainError)
                .as("без блокировки вторая транзакция теряет запись: @Version ловит гонку "
                        + "на commit (ObjectOptimisticLockingFailureException)")
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(stock(naive.getId()))
                .as("применено только одно из двух приращений")
                .isEqualTo(11);

        // Сценарий B: с блокировкой — приращения сериализованы.
        Product locked = seedProduct("T20-09 LOCKED", new BigDecimal("10.00"), 10);
        AtomicReference<Object> lockedBg = new AtomicReference<>();
        Thread lockedBgThread = new Thread(() -> {
            try {
                lockedBg.set(tx.execute(status -> TaskTestSupport.invoke(
                        productService, "adjustStockLocked", ADJUST_ARGS, locked.getId(), 1)));
            } catch (Throwable e) {
                lockedBg.set(e);
            }
        });
        Throwable lockedMainError = null;
        try {
            tx.execute(status -> {
                Optional<Product> lockedOpt = TaskTestSupport.invoke(productRepository,
                        "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-09 LOCKED");
                Product p = lockedOpt.orElseThrow();
                lockedBgThread.start();
                sleep(700);
                p.setStockQuantity(p.getStockQuantity() + 1);
                return p;
            });
        } catch (Throwable e) {
            lockedMainError = e;
        }
        lockedBgThread.join(10_000);
        assertThat(lockedMainError)
                .as("транзакция, державшая блокировку, коммитнулась без конфликтов: %s", lockedMainError)
                .isNull();
        assertThat(lockedBg.get())
                .as("adjustStockLocked дождался блокировки и завершился без исключения: %s", lockedBg.get())
                .isInstanceOf(Product.class);
        assertThat(stock(locked.getId()))
                .as("оба приращения записаны — строка сериализована блокировкой")
                .isEqualTo(12);
    }
}
