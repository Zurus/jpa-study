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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 20, задание 10. Перенос остатка между двумя товарами под
 * блокировками с устойчивым порядком (возрастание id): при параллельных
 * переносах в обе стороны deadlock невозможен (цикл ожидания
 * замыкаться не может), инвариант «суммарный остаток» сохраняется,
 * итоговые остатки точные (нет потерянных обновлений).
 *
 * Сценарий: 6 потоков (3 переносят A→B, 3 — B→A, по 10 переносов по 1
 * единице, стартовый барьер — максимальная конкуренция). При правильном
 * порядке блокировок ни одного исключения, остатки A и B возвращаются
 * к 100 (чистый перенос в обе стороны ноль). Неправильный порядок
 * (сначала «откуда», потом «куда») при конкуренции замыкает цикл
 * ожидания — H2 жертвует транзакцией (CannotAcquireLockException),
 * тест красный.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у сервиса нет метода transferStockLocked.
 */
@SpringBootTest
class TASK10Test {

    private static final Class<?>[] TRANSFER_ARGS = {Long.class, Long.class, int.class};

    private static final int THREADS_PER_DIRECTION = 3;
    private static final int OPS_PER_THREAD = 10;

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
    void parallelTransfersKeepTotalWithoutDeadlock() throws Exception {
        Product from = seedProduct("T20-10 FROM", new BigDecimal("10.00"), 100);
        Product to = seedProduct("T20-10 TO", new BigDecimal("20.00"), 100);

        CyclicBarrier barrier = new CyclicBarrier(THREADS_PER_DIRECTION * 2);
        List<Throwable> failures = Collections.synchronizedList(new ArrayList<>());
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < THREADS_PER_DIRECTION; i++) {
            threads.add(transferThread(barrier, from.getId(), to.getId(), failures));
            threads.add(transferThread(barrier, to.getId(), from.getId(), failures));
        }
        threads.forEach(Thread::start);
        for (Thread t : threads) {
            t.join(60_000);
        }
        for (Thread t : threads) {
            assertThat(t.isAlive()).as("все потоки переносов завершились").isFalse();
        }
        assertThat(failures)
                .as("без исключений: устойчивый порядок блокировок исключает deadlock "
                        + "и потерю обновлений: %s", failures)
                .isEmpty();
        assertThat(stock(from.getId()))
                .as("чистый перенос в обе стороны равен нулю — все 30 переносов A→B записаны")
                .isEqualTo(100);
        assertThat(stock(to.getId()))
                .as("все 30 переносов B→A записаны")
                .isEqualTo(100);

        // Недостаток остатка — явный сбой с откатом.
        Product empty = seedProduct("T20-10 EMPTY", new BigDecimal("30.00"), 0);
        assertThatThrownBy(() -> TaskTestSupport.invoke(productService,
                        "transferStockLocked", TRANSFER_ARGS, empty.getId(), from.getId(), 1))
                .as("перенос с пустого склада — IllegalStateException, остаток получателя не меняется")
                .isInstanceOf(IllegalStateException.class);
        assertThat(stock(from.getId())).isEqualTo(100);
    }

    private Thread transferThread(CyclicBarrier barrier, Long fromId, Long toId, List<Throwable> failures) {
        return new Thread(() -> {
            try {
                barrier.await(10, TimeUnit.SECONDS);
                for (int i = 0; i < OPS_PER_THREAD; i++) {
                    TaskTestSupport.invoke(productService, "transferStockLocked",
                            TRANSFER_ARGS, fromId, toId, 1);
                }
            } catch (Throwable e) {
                failures.add(e);
            }
        });
    }
}
