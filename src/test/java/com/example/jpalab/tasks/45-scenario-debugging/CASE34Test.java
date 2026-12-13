package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.repository.ScenarioStockValueRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 34 (4/10): custom repository без EntityManager.
 *
 * Сценарий: репорт «стоимость остатка по партии товаров»
 * (sum(price × stockQuantity)) реализован в кастомном фрагменте
 * репозитория (конвенция {@code <Base>Custom} + {@code <Base>Impl}).
 * Класс-реализация создан Spring Data по конвенции, но
 * {@code EntityManager} в него не подставляется: поле объявлено
 * без аннотации и остаётся null — вызов метода падает NPE.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/repository/
 * ScenarioStockValueRepositoryCustomImpl.java) и исправь его.
 * Тест менять нельзя.
 */
@SpringBootTest
class CASE34Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioStockValueRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-34-%'");
    }

    @Test
    void totalStockValueIsComputedByCustomRepository() {
        productRepository.save(Product.builder()
                .name("T45-34-A")
                .price(new BigDecimal("10.00"))
                .stockQuantity(5)
                .build());
        productRepository.save(Product.builder()
                .name("T45-34-B")
                .price(new BigDecimal("20.00"))
                .stockQuantity(2)
                .build());

        BigDecimal total = repository.totalStockValue("T45-34-", 2);

        assertThat(total)
                .as("сумма стоимости остатка партии: 10.00 × 5 + 20.00 × 2")
                .isEqualByComparingTo("90.00");
    }
}
