package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioProductMergeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 30 (10/10): merge возвращает управляемую копию.
 *
 * Сценарий: товар уже «живёт» на клиенте в откреплённом (detached) виде
 * (загружен {@code load} в завершённой транзакции). Метод
 * {@code applyStockUpdates} применяет к нему два последовательных
 * обновления остатка — итоговое значение в БД должно стать ПОСЛЕДНИМ
 * указанным (88).
 *
 * Проблема: {@code em.merge(detached)} копирует состояние в управляемую
 * сущность и возвращает ЕЁ, не изменяя переданный detached-объект. Код
 * игнорирует возвращаемую копию и продолжает править исходный
 * detached-объект — последнее обновление (88) теряется, в БД остаётся
 * промежуточное значение (77).
 *
 * До исправления тест красный. Исправь
 * (src/main/java/com/example/jpalab/service/ScenarioProductMergeService.java)
 * так, чтобы в БД оказался итоговый (последний) остаток.
 * Тест менять нельзя.
 */
@SpringBootTest
class CASE30Test {

    private static final String NAME = "T45-30-ITEM";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioProductMergeService mergeService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name = 'T45-30-ITEM'");
    }

    @Test
    void lastUpdateWinsAfterMerge() {
        Product product = productRepository.save(Product.builder()
                .name(NAME)
                .price(new BigDecimal("10.00"))
                .stockQuantity(10)
                .build());

        Product detached = mergeService.load(product.getId());
        mergeService.applyStockUpdates(detached, 77, 88);

        Integer stock = jdbc.queryForObject(
                "select stock_quantity from products where name = ?", Integer.class, NAME);
        assertThat(stock)
                .as("в БД должен оказаться ПОСЛЕДНИЙ (итоговый) остаток 88, "
                        + "а не промежуточное 77 из пропущенного merge")
                .isEqualTo(88);
    }
}
