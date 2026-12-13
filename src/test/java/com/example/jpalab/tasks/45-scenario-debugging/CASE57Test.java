package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioBasketReserveService;
import com.example.jpalab.service.ScenarioBasketReserveService.ReserveRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 57 (7/10): резервирование остатка «корзиной» —
 * несколькими товарами.
 *
 * <p>all-or-nothing: либо остатки списаны по ВСЕМ строкам
 * корзины, либо ни по одной. Если по какой-то строке остатка
 * не хватает, резерв отклоняется (false) и уже «проверенные»
 * списания не должны остаться в БД. Сейчас операция без
 * транзакционной границы: каждая строка коммитится отдельно,
 * отклонённая корзина оставляет частичное списание.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioBasketReserveService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE57Test {

    private static final String NAME_A = "T45-57-A";
    private static final String NAME_B = "T45-57-B";
    private static final String NAME_C = "T45-57-C";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioBasketReserveService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-57-%'");
    }

    private void saveStock(String name, int stock) {
        productRepository.save(Product.builder()
                .name(name)
                .price(BigDecimal.TEN)
                .stockQuantity(stock)
                .build());
    }

    private int stock(String name) {
        return jdbc.queryForObject(
                "select stock_quantity from products where name = ?",
                Integer.class, name);
    }

    @Test
    void rejectedBasketLeavesStockUntouched() {
        saveStock(NAME_A, 5);
        saveStock(NAME_B, 3);
        saveStock(NAME_C, 0);

        boolean first = service.reserveBasket(List.of(
                new ReserveRequest(NAME_A, 2),
                new ReserveRequest(NAME_B, 1)));
        assertThat(first)
                .as("первая корзина: остатков хватает, резерв выполнен")
                .isTrue();
        assertThat(stock(NAME_A)).isEqualTo(3);
        assertThat(stock(NAME_B)).isEqualTo(2);

        // Вторая корзина: по A остаток есть, по C — нет.
        boolean rejected = service.reserveBasket(List.of(
                new ReserveRequest(NAME_A, 1),
                new ReserveRequest(NAME_C, 2)));
        assertThat(rejected)
                .as("вторая корзина отклонена: по C не хватает остатка")
                .isFalse();

        assertThat(stock(NAME_A))
                .as("отклонённый резерв НЕ списывает остаток A "
                        + "(all-or-nothing: либо вся корзина, либо "
                        + "ничего)")
                .isEqualTo(3);
        assertThat(stock(NAME_C))
                .as("по C ничего не списано")
                .isZero();
    }
}
