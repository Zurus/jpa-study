package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioStockReservationService;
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
 * Тема 45, кейс 40 (10/10): reserve stock без блокировки.
 *
 * Сценарий: два заказа одновременно резервируют последнюю единицу
 * товара (остаток 1, каждый просит 1). Логика
 * {@code ScenarioStockReservationService.reserveStock}: «прочитать
 * остаток → решить → (медленный расчёт) → списать». Пока один
 * резерв работает, второй обязан ПОДОЖДАТЬ и увидеть уже списанный
 * остаток, после чего просто отклониться (false): успешных резервов
 * ровно один, итоговый остаток 0, потоки не падают. Сейчас
 * «проверка → решение → списание» выполняется без блокировки
 * строки: оба потока читают остаток 1, оба списывают — второй
 * «проваливается» версионным конфликтом (lost update).
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioStockReservationService.java
 * и/или src/main/java/com/example/jpalab/repository/
 * ScenarioStockReservationRepository.java) и исправь его.
 * Тест менять нельзя.
 */
@SpringBootTest
class CASE40Test {

    private static final String NAME = "T45-40-RESERVE";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioStockReservationService reservationService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name = 'T45-40-RESERVE'");
    }

    @Test
    void concurrentReserveStopsAtZeroStock() throws Exception {
        productRepository.save(Product.builder()
                .name(NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(1)
                .build());

        CyclicBarrier barrier = new CyclicBarrier(2);
        List<Boolean> results = new ArrayList<>();
        List<Throwable> errors = new ArrayList<>();
        Runnable task = () -> {
            try {
                barrier.await();
                boolean ok = reservationService.reserveStock(NAME, 1);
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
                .as("ни один поток не должен падать: «лишний» резерв вежливо "
                        + "отклоняется (false), а не проваливается конфликтом (ошибки: %s)", errors)
                .isEmpty();
        assertThat(results)
                .as("успешных резервов ровно один: второй дождётся и увидит остаток 0")
                .filteredOn(ok -> ok)
                .hasSize(1);

        Integer stock = jdbc.queryForObject(
                "select stock_quantity from products where name = ?", Integer.class, NAME);
        assertThat(stock)
                .as("итоговый остаток = 0, перерасхода нет")
                .isEqualTo(0);
    }
}
