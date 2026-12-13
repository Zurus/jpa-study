package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioMultiProductRetryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 56 (6/10): optimistic retry по нескольким
 * товарам.
 *
 * <p>Ревизия умножает цену ВСЕХ товаров из списка на фактор.
 * Расчёт ревизии медленный (в методе есть пауза «расчёта»):
 * пока он идёт, «параллельный» процесс закоммитит своё изменение
 * цены по одному из товаров (105.00 вместо 100.00). Оптимистичный
 * конфликт обязан приводить к повтору попыток поверх СВЕЖЕГО
 * состояния: фактор применяется ровно один раз, поверх последнего
 * значения. Итог: A = 100.00 × 1.10, B = 105.00 × 1.10.
 * Исключение на исчерпание повторов — баг.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioMultiProductRetryService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE56Test {

    private static final String NAME_A = "T45-56-A";
    private static final String NAME_B = "T45-56-B";
    private static final BigDecimal FACTOR = new BigDecimal("1.10");

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioMultiProductRetryService service;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-56-%'");
    }

    @Test
    void retryAppliesRevisionOnLatestState() throws InterruptedException {
        productRepository.save(Product.builder()
                .name(NAME_A).price(new BigDecimal("100.00")).stockQuantity(0).build());
        Long idB = productRepository.save(Product.builder()
                .name(NAME_B).price(new BigDecimal("100.00")).stockQuantity(0).build()).getId();

        AtomicReference<Throwable> revisionError = new AtomicReference<>();
        Thread revision = new Thread(() -> {
            try {
                service.applyPriceRevision(List.of(NAME_A, NAME_B), FACTOR);
            } catch (Throwable t) {
                revisionError.set(t);
            }
        });
        revision.start();

        // «Параллельный» процесс: в окно «медленного расчёта»
        // ревизии закоммитит своё изменение цены товара B.
        AtomicReference<Throwable> concurrentError = new AtomicReference<>();
        Thread concurrent = new Thread(() -> {
            try {
                Thread.sleep(60);
                new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                    Product fresh = productRepository.findById(idB).orElseThrow();
                    fresh.setPrice(new BigDecimal("105.00"));
                });
            } catch (Throwable t) {
                concurrentError.set(t);
            }
        });
        concurrent.start();
        concurrent.join(15_000);
        revision.join(15_000);

        assertThat(concurrentError.get())
                .as("параллельное изменение закоммичено без ошибок")
                .isNull();
        assertThat(revisionError.get())
                .as("ревизия завершается без исключения (повтор "
                        + "разрешает версионный конфликт, а не бросает "
                        + "«retry exhausted»)")
                .isNull();

        BigDecimal priceA = jdbc.queryForObject(
                "select price from products where name = ?",
                BigDecimal.class, NAME_A);
        assertThat(priceA)
                .as("фактор применён к A ровно один раз (100.00 × 1.10)")
                .isEqualByComparingTo("110.00");

        BigDecimal priceB = jdbc.queryForObject(
                "select price from products where name = ?",
                BigDecimal.class, NAME_B);
        assertThat(priceB)
                .as("фактор применён к B поверх СВЕЖЕГО значения "
                        + "(105.00 × 1.10, а не 100.00 × 1.10 × 1.10)")
                .isEqualByComparingTo("115.50");
    }
}
