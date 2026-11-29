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
import java.sql.Connection;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 20, задание 04. Таймаут блокировки в этом стеке: H2 не умеет
 * NOWAIT/WAIT в генерации Hibernate (диалект H2), поэтому запрос
 * {@code SELECT ... FOR UPDATE} на занятую строку ждёт встроенное
 * DEFAULT_LOCK_TIMEOUT H2 (суммарно ~2 c) и затем падает ошибкой
 * SQLState HYT00 / code 50200; на границе Spring это
 * {@code JpaSystemException} (HikariCP помечает соединение сломанным).
 *
 * Сценарий: «длинный» держатель (нативный JDBC, ~4 c) держит блокировку
 * строки; блокирующий поиск той же строки (метод задания 01) НЕ должен
 * ждать все 4 c — он должен упасть по таймауту (~2 c) при ещё живом
 * держателе; после commit держателя тот же поиск проходит и видит
 * закоммиченное значение.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у репозитория нет метода findByNamePessimisticWrite.
 */
@SpringBootTest
class TASK04Test {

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
    void lockRequestTimesOutInsteadOfWaitingForever() throws InterruptedException {
        Product p = seedProduct("T20-04 P", new BigDecimal("10.00"), 5);

        AtomicBoolean holderDone = new AtomicBoolean(false);
        Thread holder = new Thread(() -> {
            try (Connection c = dataSource.getConnection()) {
                c.setAutoCommit(false);
                try (java.sql.PreparedStatement st = c.prepareStatement(
                        "update products set price = ? where id = ?")) {
                    st.setBigDecimal(1, new BigDecimal("88.00"));
                    st.setLong(2, p.getId());
                    st.executeUpdate();
                }
                sleep(4000);
                c.commit();
            } catch (Exception e) {
                throw new IllegalStateException("_holder error", e);
            } finally {
                holderDone.set(true);
            }
        });
        holder.start();
        sleep(500); // держатель успел взять блокировку строки

        Throwable thrown = null;
        long start = System.currentTimeMillis();
        try {
            tx.execute(status -> {
                Optional<Product> found = TaskTestSupport.invoke(productRepository,
                        "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-04 P");
                assertThat(found).as("блокирующий поиск вернул товар").isPresent();
                return null;
            });
        } catch (Exception e) {
            thrown = e;
        }
        long elapsed = System.currentTimeMillis() - start;

        assertThat(thrown)
                .as("запрос на блокировку должен упасть по таймауту H2 (~2 c), "
                        + "а не дождаться держателя: %s", thrown)
                .isNotNull();
        assertThat(elapsed)
                .as("таймаут H2 — около 2 c (не меньше 1.5 c и не все 4 c держателя)")
                .isGreaterThanOrEqualTo(1500)
                .isLessThan(3500);
        assertThat(holderDone.get())
                .as("на момент таймаута держатель всё ещё держит блокировку")
                .isFalse();

        holder.join(8000);
        BigDecimal priceAfter = tx.execute(status -> {
            Optional<Product> found = TaskTestSupport.invoke(productRepository,
                    "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-04 P");
            return found.orElseThrow().getPrice();
        });
        assertThat(priceAfter)
                .as("после commit держателя блокирующий поиск проходит и видит новое значение")
                .isEqualByComparingTo("88.00");
    }
}
