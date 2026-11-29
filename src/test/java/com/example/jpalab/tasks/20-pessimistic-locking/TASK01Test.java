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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 20, задание 01. Пессимистичная блокировка строки: PESSIMISTIC_WRITE.
 *
 * Контракт задания (см. tasks/20-pessimistic-locking/README.md):
 * метод репозитория com.example.jpalab.repository.ProductRepository
 *   Optional&lt;Product&gt; findByNamePessimisticWrite(String name)
 * с блокировкой строки уровня PESSIMISTIC_WRITE. Поведение: вызов в открытой
 * транзакции блокирует строку до конца транзакции (commit/rollback);
 * конкурентный блокирующий поиск той же строки из другой транзакции
 * ждёт, пока первая транзакция завершится, и только потом выполняется.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у репозитория нет метода findByNamePessimisticWrite.
 */
@SpringBootTest
class TASK01Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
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
    void pessimisticWriteLockBlocksConcurrentLockedRead() throws InterruptedException {
        seedProduct("T20-01 P", new BigDecimal("10.00"), 10);

        AtomicReference<Object> bgResult = new AtomicReference<>();
        AtomicBoolean bgDone = new AtomicBoolean(false);
        Thread[] bgRef = new Thread[1];

        tx.execute(status -> {
            Optional<Product> mine = TaskTestSupport.invoke(productRepository,
                    "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-01 P");
            assertThat(mine).as("блокирующий поиск вернул товар").isPresent();
            assertThat(mine.get().getStockQuantity()).isEqualTo(10);

            Thread bg = new Thread(() -> {
                try {
                    bgResult.set(tx.execute(s2 -> TaskTestSupport.invoke(productRepository,
                            "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-01 P")));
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
                    .as("конкурентный блокирующий поиск той же строки должен ждать, пока внешняя транзакция держит блокировку")
                    .isFalse();
            return null;
        });

        bgRef[0].join(10_000);
        assertThat(bgRef[0].isAlive()).as("после commit внешней транзакции конкурентный поиск завершился").isFalse();
        assertThat(bgResult.get()).as("конкурентный поиск не упал").isInstanceOf(Optional.class);
        Optional<Product> bgValue = (Optional<Product>) bgResult.get();
        assertThat(bgValue).as("после ожидания блокировка снята и товар прочитан").isPresent();
        assertThat(bgValue.get().getName()).isEqualTo("T20-01 P");
    }
}
