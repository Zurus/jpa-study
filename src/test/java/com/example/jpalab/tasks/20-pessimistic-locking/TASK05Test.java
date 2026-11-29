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
 * Тема 20, задание 05. Области действия блокировки: пессимистичная
 * блокировка — строковая, а не табличная. Держатель блокирует строку X;
 * конкурентная блокировка другой строки Y проходит сразу, а блокировка
 * той же строки X ждёт до commit держателя.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у репозитория нет метода findByNamePessimisticWrite.
 */
@SpringBootTest
class TASK05Test {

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
    void rowLockDoesNotBlockOtherRows() throws InterruptedException {
        seedProduct("T20-05 X", new BigDecimal("10.00"), 1);
        seedProduct("T20-05 Y", new BigDecimal("20.00"), 2);

        AtomicReference<Object> yResult = new AtomicReference<>();
        AtomicBoolean yDone = new AtomicBoolean(false);
        AtomicReference<Object> xResult = new AtomicReference<>();
        AtomicBoolean xDone = new AtomicBoolean(false);
        Thread[] xRef = new Thread[1];

        tx.execute(status -> {
            Optional<Product> mine = TaskTestSupport.invoke(productRepository,
                    "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-05 X");
            assertThat(mine).as("держатель заблокировал строку X").isPresent();

            Thread yThread = new Thread(() -> {
                try {
                    yResult.set(tx.execute(s2 -> TaskTestSupport.invoke(productRepository,
                            "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-05 Y")));
                } catch (Throwable e) {
                    yResult.set(e);
                } finally {
                    yDone.set(true);
                }
            });
            Thread xThread = new Thread(() -> {
                try {
                    xResult.set(tx.execute(s2 -> TaskTestSupport.invoke(productRepository,
                            "findByNamePessimisticWrite", new Class<?>[]{String.class}, "T20-05 X")));
                } catch (Throwable e) {
                    xResult.set(e);
                } finally {
                    xDone.set(true);
                }
            });
            xRef[0] = xThread;
            yThread.start();
            xThread.start();
            sleep(700);
            assertThat(yDone.get())
                    .as("блокировка другой строки Y не зависит от блокировки X и прошла сразу")
                    .isTrue();
            assertThat(xDone.get())
                    .as("блокировка той же строки X ждёт commit держателя")
                    .isFalse();
            return null;
        });

        assertThat(yResult.get()).as("блокирующий поиск Y не упал").isInstanceOf(Optional.class);
        assertThat((Optional<Product>) yResult.get()).isPresent();

        xRef[0].join(10_000);
        assertThat(xRef[0].isAlive()).as("после commit держателя блокировка X снята и конкурент завершился").isFalse();
        assertThat(xResult.get()).as("блокирующий поиск X не упал").isInstanceOf(Optional.class);
        assertThat((Optional<Product>) xResult.get()).as("конкурент прочитал строку X после ожидания").isPresent();
    }
}
