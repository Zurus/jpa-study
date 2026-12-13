package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioDiscountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 39 (9/10): optimistic retry с дублированием.
 *
 * Сценарий: разовая скидка на товар, клиент повторяет запрос
 * (таймаут/версионный конфликт) с тем же idempotency-ключом.
 * Контракт: операция идемпотентна по ключу — повторный вызов
 * с тем же ключом НЕ применяет скидку повторно (100.00 → 90.00,
 * а не 81.00) и НЕ дублирует запись журнала operation_logs
 * (ровно одна строка, а не две). Сейчас операция без контроля
 * ключа: повторный вызов применяет скидку «поверх» и дублирует
 * запись журнала.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioDiscountService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE39Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioDiscountService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from operation_logs where product_id in "
                + "(select id from products where name like 'T45-39-%')");
        jdbc.update("delete from idempotency_records where op_key like 'T45-39-%'");
        jdbc.update("delete from products where name like 'T45-39-%'");
    }

    @Test
    void retriedDiscountIsAppliedOnce() {
        Product product = productRepository.save(Product.builder()
                .name("T45-39-P1")
                .price(new BigDecimal("100.00"))
                .stockQuantity(1)
                .build());

        // Клиент не получил ответ и повторяет запрос с тем же idempotency-ключом.
        service.applyDiscount("T45-39-KEY-1", product.getId(), 10);
        service.applyDiscount("T45-39-KEY-1", product.getId(), 10);

        BigDecimal price = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, product.getId());
        assertThat(price)
                .as("скидка применена один раз (повтор с тем же ключом — no-op)")
                .isEqualByComparingTo("90.00");

        int logRows = jdbc.queryForObject(
                "select count(*) from operation_logs where product_id = ? and kind = 'DISCOUNT'",
                Integer.class, product.getId());
        assertThat(logRows)
                .as("«побочный эффект» (запись журнала) не дублируется повтором")
                .isEqualTo(1);
    }
}
