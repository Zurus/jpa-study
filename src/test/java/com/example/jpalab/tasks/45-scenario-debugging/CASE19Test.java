package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.exception.ScenarioSyncException;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioPriceSyncService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 45, кейс 19 (9/10): @Transactional без rollbackFor.
 *
 * Сценарий: пакетная синхронизация цен
 * ({@code ScenarioPriceSyncService.syncPrices}). Бизнес-контракт:
 * партия атомарна — если хотя бы одно изменение в партии не проходит
 * валидацию (отрицательная цена), изменения НЕ применяются вообще.
 * Сейчас невалидная партия частично коммитится: изменение, которое
 * успело примениться до ошибки, остаётся в БД.
 *
 * До исправления тест красный. Найди баг в
 * src/main/java/com/example/jpalab/service/ScenarioPriceSyncService.java
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE19Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioPriceSyncService syncService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-19-%'");
    }

    @Test
    void invalidBatchRollsWholeSync() {
        Product p1 = productRepository.save(Product.builder()
                .name("T45-19-P1")
                .price(new BigDecimal("100.00"))
                .stockQuantity(1)
                .build());
        Product p2 = productRepository.save(Product.builder()
                .name("T45-19-P2")
                .price(new BigDecimal("200.00"))
                .stockQuantity(1)
                .build());

        Map<Long, BigDecimal> batch = new LinkedHashMap<>();
        batch.put(p1.getId(), new BigDecimal("50.00"));
        batch.put(p2.getId(), new BigDecimal("-5.00"));

        assertThatThrownBy(() -> syncService.syncPrices(batch))
                .as("невалидное значение в партии — ScenarioSyncException")
                .isInstanceOf(ScenarioSyncException.class);

        BigDecimal p1Price = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, p1.getId());
        assertThat(p1Price)
                .as("атомарность: допустимое изменение из партии НЕ закоммичено вместе с невалидным")
                .isEqualByComparingTo(new BigDecimal("100.00"));
    }
}
