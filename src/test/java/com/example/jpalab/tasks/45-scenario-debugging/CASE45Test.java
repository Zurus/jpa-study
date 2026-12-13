package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioPriceReportRepository;
import com.example.jpalab.service.ScenarioPriceReportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 45 (5/10): пагинация с фильтром и неустойчивым
 * порядком.
 *
 * <p>Сценарий: отчёт «все товары с ценой не ниже минимальной»
 * читается страницами по {@code PageRequest} (темы 07/08:
 * фильтрация + постраничная выборка). Три товара делят одну
 * и ту же цену — ключ сортировки. Контракт: каждый товар
 * попадает в экспорт ровно ОДИН раз. Сейчас «дедупликация по
 * ключу сортировки» выбрасывает из экспорта всех, кто делит
 * цену с чужим товаром: из пяти подходящих товаров остаётся
 * три.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/service/
 * ScenarioPriceReportService.java}) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE45Test {

    private static final String PREFIX = "T45-45-";

    @Autowired
    private ScenarioPriceReportRepository productRepository;

    @Autowired
    private ScenarioPriceReportService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like ?", PREFIX + "%");
    }

    @Test
    void exportIncludesEveryProductOnce() {
        // Шесть товаров: один дешевле фильтра, три делят цену 15.00,
        // два — дороже. Подходящих (>= 15.00) — ровно пять.
        productRepository.save(Product.builder().name(PREFIX + "01").price(new BigDecimal("10.00")).stockQuantity(0).build());
        productRepository.save(Product.builder().name(PREFIX + "02").price(new BigDecimal("15.00")).stockQuantity(0).build());
        productRepository.save(Product.builder().name(PREFIX + "03").price(new BigDecimal("15.00")).stockQuantity(0).build());
        productRepository.save(Product.builder().name(PREFIX + "04").price(new BigDecimal("15.00")).stockQuantity(0).build());
        productRepository.save(Product.builder().name(PREFIX + "05").price(new BigDecimal("20.00")).stockQuantity(0).build());
        productRepository.save(Product.builder().name(PREFIX + "06").price(new BigDecimal("25.00")).stockQuantity(0).build());

        List<Product> exported = service.exportPricesAtLeast(new BigDecimal("15.00"), 2);

        Set<String> names = exported.stream().map(Product::getName).collect(Collectors.toSet());
        assertThat(exported)
                .as("в экспорте ровно пять подходящих товаров, каждый один раз")
                .hasSize(5);
        assertThat(names)
                .as("все три товара с ценой 15.00 в экспорте присутствуют")
                .contains(PREFIX + "02", PREFIX + "03", PREFIX + "04", PREFIX + "05", PREFIX + "06");
        assertThat(names)
                .as("товар дешевле фильтра в экспорт не попадает")
                .doesNotContain(PREFIX + "01");
    }
}
