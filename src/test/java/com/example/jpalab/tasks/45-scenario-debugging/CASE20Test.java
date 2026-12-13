package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioReserveService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 20 (10/10): @Lock вне транзакции.
 *
 * Сценарий: два заказа одновременно резервируют один товар
 * (остаток 10, каждый просит 8). Логика
 * {@code ScenarioReserveService.reserveStock}: «прочитать остаток под
 * блокировкой строки (SELECT ... FOR UPDATE), подождать расчёт
 * (~150 мс), списать». Пока один резерв работает, второй обязан
 * ПОДОЖДАТЬ блокировку и увидеть уже списанный остаток — тогда
 * резерв успеет только один, и итоговый остаток будет 2.
 *
 * Сейчас блокировка не работает (вызов вне транзакции): оба потока
 * читают остаток 10, оба списывают, и «успешных» резервов два.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioReserveService.java
 * и/или src/main/java/com/example/jpalab/repository/ScenarioReserveRepository.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE20Test {

    private static final String NAME = "T45-20-RESERVE";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioReserveService reserveService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name = 'T45-20-RESERVE'");
    }

    @Test
    void concurrentReserveDoesNotLoseUpdates() throws Exception {
        productRepository.save(Product.builder()
                .name(NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(10)
                .build());

        CyclicBarrier barrier = new CyclicBarrier(2);
        List<Boolean> results = new ArrayList<>();
        List<Throwable> errors = new ArrayList<>();
        Runnable task = () -> {
            try {
                barrier.await();
                boolean ok = reserveService.reserveStock(NAME, 8);
                synchronized (results) {
                    results.add(ok);
                }
            } catch (Throwable t) {
                synchronized (errors) {
                    errors.add(t);
                }
            }
        };
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join(10_000);
        t2.join(10_000);

        assertThat(errors)
                .as("оба потока завершились (ошибки: %s)", errors)
                .isEmpty();
        assertThat(results)
                .as("успешных резервов ровно один: второй дождётся блокировки и увидит списанный остаток")
                .filteredOn(ok -> ok)
                .hasSize(1);

        Integer stock = jdbc.queryForObject(
                "select stock_quantity from products where name = ?", Integer.class, NAME);
        assertThat(stock)
                .as("итоговый остаток = 10 - 8")
                .isEqualTo(2);
    }
}
