package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 09 (9/10): @Modifying без @Transactional.
 *
 * Сценарий: ночная перестановка остатков — весь «прилавок» партии
 * выставляется одним bulk-UPDATE. {@code ScenarioStockService.
 * restockByPrefix} не выполняет bulk-операцию: bulk-запрос требует
 * транзакционную границу.
 *
 * Тест НЕ транзакционный (иначе bulk-запрос получит транзакцию теста
 * и баг спрячется).
 *
 * До исправления тест красный (вызов падает с исключением). Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioStockService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE09Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-09-%'");
    }

    @Test
    void bulkRestockAppliesToWholeBatch() {
        for (String suffix : new String[]{"A", "B", "C"}) {
            productRepository.save(Product.builder()
                    .name("T45-09-" + suffix)
                    .price(new BigDecimal("50.00"))
                    .stockQuantity(1)
                    .build());
        }

        Object service = applicationContext.getBean("scenarioStockService");
        int affected = TaskTestSupport.invoke(service, "restockByPrefix",
                new Class<?>[]{String.class, int.class}, "T45-09-%", 7);

        assertThat(affected)
                .as("bulk-UPDATE затронул всю партию (3 строки)")
                .isEqualTo(3);

        Integer rows = jdbc.queryForObject(
                "select count(*) from products where name like 'T45-09-%' and stock_quantity = 7",
                Integer.class);
        assertThat(rows)
                .as("остаток 7 записан у всей партии в БД")
                .isEqualTo(3);
    }
}
