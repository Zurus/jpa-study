package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 05 (5/10): dirty checking без save().
 *
 * Сценарий: складской менеджер меняет цену существующего товара.
 * В сервисе {@code ScenarioPricingService.updatePrice} явного
 * {@code save()} нет: изменение загруженного товара должно попасть в БД
 * благодаря dirty checking к концу транзакционной работы.
 *
 * Тест НЕ транзакционный; состояние БД — через JdbcTemplate (мимо L1-кэша).
 *
 * До исправления тест красный (цена в БД не изменилась). Найди баг в
 * src/main/java/com/example/jpalab/service/ScenarioPricingService.java
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE05Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-05-%'");
    }

    @Test
    void priceChangeIsAppliedWithoutExplicitSave() {
        Product product = productRepository.save(Product.builder()
                .name("T45-05-WIDGET")
                .price(new BigDecimal("100.00"))
                .stockQuantity(1)
                .build());

        Object service = applicationContext.getBean("scenarioPricingService");
        TaskTestSupport.invoke(service, "updatePrice",
                new Class<?>[]{long.class, BigDecimal.class},
                product.getId(), new BigDecimal("150.00"));

        BigDecimal price = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, product.getId());
        assertThat(price)
                .as("изменение цены попало в БД (dirty checking, без явного save())")
                .isEqualByComparingTo(new BigDecimal("150.00"));
    }
}
