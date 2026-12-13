package com.example.jpalab.tasks.t45;

import com.example.jpalab.repository.ScenarioIdempotentCatalogRepository;
import com.example.jpalab.service.ScenarioIdempotentCatalogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 41 (1/10): идемпотентная операция с повторным
 * вызовом.
 *
 * <p>Сценарий: интеграционный фид присылает товар по
 * {@code externalSku} (UNIQUE-колонка-идентификатор, тема 41).
 * Контракт {@code upsertByExternalSku}: повторный вызов с тем же
 * ключом возвращает УЖЕ существующий товар — без дубликата и
 * без падения. Сейчас повторный вызов создаёт новую строку
 * (нарушение UNIQUE или дубль).</p>
 *
 * <p>До исправления тест красный. Найди баг
 * ({@code src/main/java/com/example/jpalab/service/
 * ScenarioIdempotentCatalogService.java}) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE41Test {

    private static final String SKU = "T45-41-SKU";
    private static final String NAME = "T45-41-ITEM";

    @Autowired
    private ScenarioIdempotentCatalogService service;

    @Autowired
    private ScenarioIdempotentCatalogRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where external_sku = ?", SKU);
    }

    @Test
    void sameExternalSkuReturnsSameProduct() {
        Long id1 = service.upsertByExternalSku(SKU, NAME, new BigDecimal("10.00"));
        // Повторный вызов (повторная доставка из фида): тот же ключ.
        Long id2 = service.upsertByExternalSku(SKU, NAME, new BigDecimal("12.00"));

        assertThat(id2)
                .as("повторный вызов с тем же externalSku возвращает тот же товар")
                .isEqualTo(id1);

        Integer count = jdbc.queryForObject(
                "select count(*) from products where external_sku = ?", Integer.class, SKU);
        assertThat(count)
                .as("в таблице ровно одна строка с этим externalSku")
                .isEqualTo(1);

        assertThat(repository.findByExternalSku(SKU))
                .as("по ключу находится единственный товар")
                .hasValueSatisfying(p -> assertThat(p.getId()).isEqualTo(id1));
    }
}
