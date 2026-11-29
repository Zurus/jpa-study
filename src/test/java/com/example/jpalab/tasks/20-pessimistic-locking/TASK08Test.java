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
 * Тема 20, задание 08. Особенности стека: в H2 у диалекта Hibernate нет
 * {@code FOR SHARE}, поэтому {@code PESSIMISTIC_READ} генерирует тот же
 * {@code SELECT ... FOR UPDATE}, что и PESSIMISTIC_WRITE. Отсюда —
 * «второе» чтение с блокировкой той же строки ждёт commit первого
 * (в отличие от СУБД с FOR SHARE, где два READ не блокируют друг друга),
 * и после commit видит уже закоммиченное значение.
 *
 * Тест НЕ транзакционный: реальные транзакции — только через
 * TransactionTemplate (H2 READ COMMITTED). До реализации тест красный:
 * у репозитория нет метода findByNamePessimisticRead.
 */
@SpringBootTest
class TASK08Test {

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
    void secondPessimisticReadWaitsForFirstOnH2() throws InterruptedException {
        seedProduct("T20-08 P", new BigDecimal("10.00"), 7);

        AtomicReference<Object> bgResult = new AtomicReference<>();
        AtomicBoolean bgDone = new AtomicBoolean(false);
        Thread[] bgRef = new Thread[1];

        tx.execute(status -> {
            Optional<Product> mine = TaskTestSupport.invoke(productRepository,
                    "findByNamePessimisticRead", new Class<?>[]{String.class}, "T20-08 P");
            assertThat(mine).as("первое чтение с блокировкой вернуло товар").isPresent();

            Thread bg = new Thread(() -> {
                try {
                    bgResult.set(tx.execute(s2 -> TaskTestSupport.invoke(productRepository,
                            "findByNamePessimisticRead", new Class<?>[]{String.class}, "T20-08 P")));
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
                    .as("в H2 PESSIMISTIC_READ берёт эксклюзивную строковую блокировку (FOR UPDATE): "
                            + "второе блокирующее чтение той же строки должно ждать commit первого")
                    .isFalse();
            mine.get().setPrice(new BigDecimal("15.00"));
            return null;
        });

        bgRef[0].join(10_000);
        assertThat(bgRef[0].isAlive()).as("после commit первого чтения второе завершилось").isFalse();
        assertThat(bgResult.get()).as("второе блокирующее чтение не упало").isInstanceOf(Optional.class);
        Optional<Product> bgValue = (Optional<Product>) bgResult.get();
        assertThat(bgValue).isPresent();
        assertThat(bgValue.get().getPrice())
                .as("после ожидания второе чтение видит закоммиченное значение (15.00), а не старый снимок (10.00)")
                .isEqualByComparingTo("15.00");
    }
}
