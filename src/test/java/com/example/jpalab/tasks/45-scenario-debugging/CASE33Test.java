package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioBulkPromoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 33 (3/10): bulk operations и persistence context.
 *
 * Сценарий: акция — остаток партии поднимается bulk-обновлением
 * (JPQL UPDATE одним запросом), а цена меняется «через» те же
 * сущности, которые были загружены ДО bulk-обновления. Контракт:
 * в БД должен остаться и результат bulk-обновления (10 + 5 = 15),
 * и новая цена (10.00 × 1.10 = 11.00). Сейчас bulk-обновление
 * «перетирается»: flush управляемых сущностей пишет старое значение
 * остатка из снапшота обратно в БД.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioBulkPromoService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE33Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioBulkPromoService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-33-%'");
    }

    @Test
    void bulkStockUpdateSurvivesManagedFlush() {
        Product a = productRepository.save(Product.builder()
                .name("T45-33-A")
                .price(new BigDecimal("10.00"))
                .stockQuantity(10)
                .build());
        Product b = productRepository.save(Product.builder()
                .name("T45-33-B")
                .price(new BigDecimal("20.00"))
                .stockQuantity(10)
                .build());

        service.applyPromo(List.of(a.getId(), b.getId()), 5, new BigDecimal("1.10"));

        Integer stockA = jdbc.queryForObject(
                "select stock_quantity from products where id = ?", Integer.class, a.getId());
        BigDecimal priceA = jdbc.queryForObject(
                "select price from products where id = ?", BigDecimal.class, a.getId());
        assertThat(stockA)
                .as("bulk-обновление остатка не должно перетираться flush'ем управляемых сущностей")
                .isEqualTo(15);
        assertThat(priceA)
                .as("цена изменена через управляемые сущности")
                .isEqualByComparingTo("11.00");

        Integer stockB = jdbc.queryForObject(
                "select stock_quantity from products where id = ?", Integer.class, b.getId());
        assertThat(stockB).as("партия обновлена целиком").isEqualTo(15);
    }
}
