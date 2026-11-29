package com.example.jpalab.tasks.t20;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ProductService;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 20, задание 06. Резервирование склада без «перепродажи»:
 * check-then-act («остаток >= qty? → минус qty») выполняется над строкой,
 * заблокированной PESSIMISTIC_WRITE, в одной транзакции.
 *
 * Фаза 1 (без конкуренции): остаток 1 — одна единица бронируется (true),
 * вторая — false.
 * Фаза 2 (конкуренция): «соперник» (простое чтение без блокировки в
 * открытой транзакции) снимает последнюю единицу и коммитит; резерв
 * (студенческий метод) ждёт его commit, видит остаток 0 и возвращает
 * false — без блокировки обе транзакции бы «забрали» одну единицу.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у сервиса нет метода reserveStock.
 */
@SpringBootTest
class TASK06Test {

    private static final Class<?>[] RESERVE_ARGS = {Long.class, int.class};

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

    @PersistenceContext
    private EntityManager entityManager;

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
    void reserveStockDoesNotOversell() throws InterruptedException {
        // Фаза 1: без конкуренции.
        Product a = seedProduct("T20-06 A", new BigDecimal("10.00"), 1);
        Boolean first = TaskTestSupport.invoke(productService, "reserveStock", RESERVE_ARGS, a.getId(), 1);
        assertThat(first).as("единица есть — бронь успешна").isTrue();
        assertThat(stock(a.getId())).as("остаток уменьшен на 1").isZero();
        Boolean second = TaskTestSupport.invoke(productService, "reserveStock", RESERVE_ARGS, a.getId(), 1);
        assertThat(second).as("остатка нет — бронь отклонена, без отрицательного склада").isFalse();

        // Фаза 2: конкурент без блокировки снимает последнюю единицу первым.
        Product b = seedProduct("T20-06 B", new BigDecimal("10.00"), 1);
        AtomicReference<Object> bgResult = new AtomicReference<>();
        Thread bg = new Thread(() -> {
            try {
                bgResult.set(tx.execute(s -> TaskTestSupport.invoke(
                        productService, "reserveStock", RESERVE_ARGS, b.getId(), 1)));
            } catch (Throwable e) {
                bgResult.set(e);
            }
        });

        Throwable mainError = null;
        try {
            tx.execute(status -> {
                Product rival = productRepository.findById(b.getId()).orElseThrow();
                rival.setStockQuantity(rival.getStockQuantity() - 1); // последняя единица у соперника
                entityManager.flush(); // UPDATE записан — соперник держит строковую блокировку
                bg.start();
                sleep(700);
                return rival;
            });
        } catch (Throwable e) {
            mainError = e;
        }
        bg.join(10_000);

        assertThat(mainError)
                .as("транзакция соперника должна коммитнуться (у неё последняя единица); "
                        + "если упала — резерв не читал строку под блокировкой: %s", mainError)
                .isNull();
        assertThat(bgResult.get())
                .as("резерв завершился без исключения: %s", bgResult.get())
                .isInstanceOf(Boolean.class);
        assertThat((Boolean) bgResult.get())
                .as("единица уже закоммичена соперником — перепродажи нет")
                .isFalse();
        assertThat(stock(b.getId())).as("итоговый остаток — ровно 0, не отрицательный").isZero();
    }
}
