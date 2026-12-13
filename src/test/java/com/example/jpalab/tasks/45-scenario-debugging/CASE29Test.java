package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioProductLookupService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 29 (9/10): getReference возвращает прокси, а не null.
 *
 * Сценарий: {@code ScenarioProductLookupService.findProductOrNull}
 * возвращает товар по id либо {@code null}, если такого товара нет.
 *
 * Проблема: для загрузки используется {@code em.getReference}, который
 * не читает строку из БД, а создаёт LAZY-прокси по первичному ключу — и
 * делает это даже для НЕ СУЩЕСТВУЮЩЕГО id. Поэтому метод никогда не
 * возвращает {@code null}: на несуществующий товар приходит «пустой»
 * прокси, и проверка {@code != null} обманывается.
 *
 * До исправления тест красный. Исправь
 * (src/main/java/com/example/jpalab/service/ScenarioProductLookupService.java)
 * так, чтобы для отсутствующего товара метод возвращал {@code null}.
 * Тест менять нельзя.
 */
@SpringBootTest
class CASE29Test {

    private static final String NAME = "T45-29-ITEM";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioProductLookupService lookupService;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name = 'T45-29-ITEM'");
    }

    @Test
    void missingProductReturnsNull() {
        Product product = productRepository.save(Product.builder()
                .name(NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(5)
                .build());

        assertThat(lookupService.findProductOrNull(product.getId()))
                .as("существующий товар возвращается")
                .isNotNull();

        Long missingId = 999_999_999L;
        assertThat(lookupService.findProductOrNull(missingId))
                .as("для несуществующего id метод должен вернуть null, "
                        + "а не «пустой» LAZY-прокси")
                .isNull();
    }
}
