package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioKeysetCatalogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 35 (5/10): keyset pagination без tie-breaker.
 *
 * Сценарий: экспорт каталога страницами «дальше по курсору»
 * (keyset pagination) в порядке роста цены. Курсор хранит только
 * последнюю цену. Контракт: каждый товар попадает в экспорт ровно
 * ОДИН раз, сколько бы товаров ни делили одну и ту же цену.
 * Сейчас товары с ценой, равной цене последней строки предыдущей
 * страницы, пропускаются ({@code price > :last}) и теряются.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioKeysetCatalogService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE35Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioKeysetCatalogService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-35-%'");
    }

    @Test
    void exportCoversEveryProductExactlyOnce() {
        List<String> prices = List.of("5001.00", "5001.00", "5001.00", "5002.00", "5003.00");
        List<Long> fixtureIds = new ArrayList<>();
        for (int i = 0; i < prices.size(); i++) {
            Product saved = productRepository.save(Product.builder()
                    .name("T45-35-P" + (i + 1))
                    .price(new BigDecimal(prices.get(i)))
                    .stockQuantity(1)
                    .build());
            fixtureIds.add(saved.getId());
        }

        List<Product> exported = service.exportAll("T45-35-", 2);

        Set<Long> exportedIds = exported.stream()
                .map(Product::getId)
                .collect(Collectors.toSet());
        assertThat(exportedIds.size())
                .as("дублировать строки экспорт не должен")
                .isEqualTo(exported.size());
        assertThat(exported)
                .as("экспорт не должен терять строки: курсор без tie-breaker "
                        + "пропускает товары с ценой, равной курсору")
                .hasSize(5);
        assertThat(exportedIds)
                .as("в экспорте каждый товар партии ровно один раз")
                .containsExactlyInAnyOrderElementsOf(fixtureIds);
    }
}
