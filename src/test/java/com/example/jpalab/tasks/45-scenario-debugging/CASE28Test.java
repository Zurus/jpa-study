package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioProductUpdateService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 28 (8/10): dirty checking после открепления.
 *
 * Сценарий: {@code ScenarioProductUpdateService.updateStock} обновляет
 * остаток товара. Автор кода полагался на dirty checking: загрузил
 * сущность, изменил поле и ждал, что Hibernate сам зафиксирует изменение.
 *
 * Проблема: {@code findById} выполняется в своей транзакции и возвращает
 * ОТКРЕПЛЁННУЮ (detached) сущность, а метод не обёрнут в транзакцию — в
 * текущем контексте персистентности сущность не управляется. Изменение
 * detached-объекта Hibernate не видит: оно молча теряется, и в БД
 * остаётся старое значение.
 *
 * До исправления тест красный. Исправь
 * (src/main/java/com/example/jpalab/service/ScenarioProductUpdateService.java)
 * так, чтобы обновление реально сохранялось. Тест менять нельзя.
 */
@SpringBootTest
class CASE28Test {

    private static final String NAME = "T45-28-ITEM";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioProductUpdateService updateService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name = 'T45-28-ITEM'");
    }

    @Test
    void stockUpdateIsPersisted() {
        Product product = productRepository.save(Product.builder()
                .name(NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(10)
                .build());

        updateService.updateStock(product.getId(), 42);

        Integer stock = jdbc.queryForObject(
                "select stock_quantity from products where name = ?", Integer.class, NAME);
        assertThat(stock)
                .as("обновление остатка должно быть сохранено в БД (42), а не потеряно")
                .isEqualTo(42);
    }
}
