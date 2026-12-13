package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioProductBatchUpdateRepository;
import com.example.jpalab.service.ScenarioProductBatchUpdateService;
import com.example.jpalab.service.ScenarioProductBatchUpdateService.PriceRow;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 44 (4/10): batch update с частичным сбоем.
 *
 * <p>Сценарий: прайс-лист приходит пакетом строк, и пакет
 * обязан применяться атомарно (тема 44): либо все строки
 * применены, либо ни одной. В пакете есть «плохая» строка —
 * на несуществующий товар. Сейчас сбой плохой строки
 * проглатывается, и остальные строки пакета коммитится
 * без неё — частичное применение.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/service/
 * ScenarioProductBatchUpdateService.java}) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE44Test {

    private static final String NAME_1 = "T45-44-A";
    private static final String NAME_2 = "T45-44-B";

    @Autowired
    private ScenarioProductBatchUpdateRepository productRepository;

    @Autowired
    private ScenarioProductBatchUpdateService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name in (?, ?)", NAME_1, NAME_2);
    }

    @Test
    void badRowRollsBackWholeBatch() {
        productRepository.save(Product.builder().name(NAME_1).price(new BigDecimal("10.00")).stockQuantity(0).build());
        productRepository.save(Product.builder().name(NAME_2).price(new BigDecimal("10.00")).stockQuantity(0).build());

        List<PriceRow> batch = List.of(
                new PriceRow(NAME_1, new BigDecimal("11.11")),
                new PriceRow("T45-44-MISSING", new BigDecimal("1.00")),
                new PriceRow(NAME_2, new BigDecimal("22.22")));

        assertThatThrownBy(() -> service.applyPrices(batch))
                .as("сбой одной строки не проглатывается: пакет не применен")
                .isInstanceOf(IllegalArgumentException.class);

        BigDecimal price1 = jdbc.queryForObject(
                "select price from products where name = ?", BigDecimal.class, NAME_1);
        BigDecimal price2 = jdbc.queryForObject(
                "select price from products where name = ?", BigDecimal.class, NAME_2);
        assertThat(price1)
                .as("цены не изменились: применённые строки откатились вместе с пакетом")
                .isEqualByComparingTo("10.00");
        assertThat(price2)
                .isEqualByComparingTo("10.00");
    }
}
