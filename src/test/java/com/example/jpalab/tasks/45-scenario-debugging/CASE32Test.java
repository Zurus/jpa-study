package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Case32StockItem;
import com.example.jpalab.repository.Case32StockItemRepository;
import com.example.jpalab.service.ScenarioStockAdjustService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 32 (2/10): @Transactional — self-invocation.
 *
 * Сценарий: выровнять остаток по списку позиций склада. Контракт:
 * каждая позиция обновляется в СВОЙ транзакционной границе —
 * {@code applyStockInOwnTransaction} помечен {@code @Transactional},
 * но вызывается напрямую из метода того же класса (без прокси),
 * поэтому граница не открывается и {@code em.find} выполняется
 * вне транзакции.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioStockAdjustService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE32Test {

    @Autowired
    private Case32StockItemRepository repository;

    @Autowired
    private ScenarioStockAdjustService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from case32_stock_item where name like 'T45-32-%'");
    }

    @Test
    void eachItemIsAdjustedInFreshTransaction() {
        List<Case32StockItem> items = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            items.add(repository.save(new Case32StockItem("T45-32-" + i, 10)));
        }

        service.adjustStocks(items.stream().map(Case32StockItem::getId).toList(), 55);

        List<Integer> quantities = jdbc.query(
                "select quantity from case32_stock_item where name like 'T45-32-%' order by name",
                (rs, rowNum) -> rs.getInt(1));
        assertThat(quantities)
                .as("остаток каждой позиции установлен в пределах своей транзакционной границы")
                .containsExactly(55, 55, 55);
    }
}
