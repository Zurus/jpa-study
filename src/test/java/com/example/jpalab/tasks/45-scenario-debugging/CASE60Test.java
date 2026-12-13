package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioBulkPriceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 60 (10/10): batch update и Auditing.
 *
 * <p>Пакетное обновление цен по категории обязано обновлять и
 * аудиторский штамп {@code updated_at} каждой изменённой строки
 * (Auditing): «когда цену поменяли» видно по каждой строке.
 * Bulk-UPDATE (JPQL) не проходит через JPA-сущности: слушатели
 * не срабатывают, {@code updated_at} остаётся устаревшим
 * (время вставки).</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioBulkPriceService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE60Test {

    private static final String CATEGORY = "T45-60-CAT";

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioBulkPriceService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T45-60-%')");
        jdbc.update("delete from products where name like 'T45-60-%'");
        jdbc.update("delete from categories where name like 'T45-60-%'");
    }

    private LocalDateTime updatedAt(Long id) {
        return jdbc.queryForObject(
                "select updated_at from products where id = ?",
                LocalDateTime.class, id);
    }

    private BigDecimal price(Long id) {
        return jdbc.queryForObject(
                "select price from products where id = ?",
                BigDecimal.class, id);
    }

    @Test
    void categoryPriceUpdateRefreshesAuditingTimestamp() throws InterruptedException {
        Category category = categoryRepository.save(
                Category.builder().name(CATEGORY).build());

        List<Long> ids = List.of(
                productRepository.save(Product.builder()
                        .name("T45-60-P1")
                        .price(new BigDecimal("10.00"))
                        .stockQuantity(0)
                        .category(category)
                        .build()).getId(),
                productRepository.save(Product.builder()
                        .name("T45-60-P2")
                        .price(new BigDecimal("20.00"))
                        .stockQuantity(0)
                        .category(category)
                        .build()).getId(),
                productRepository.save(Product.builder()
                        .name("T45-60-P3")
                        .price(new BigDecimal("30.00"))
                        .stockQuantity(0)
                        .category(category)
                        .build()).getId());

        // Штамп «до» по каждой строке.
        var before = new java.util.HashMap<Long, LocalDateTime>();
        for (Long id : ids) {
            before.put(id, updatedAt(id));
        }
        // Пауза, чтобы «до» гарантированно было раньше «после».
        Thread.sleep(100);

        int updated = service.updatePricesByCategory(CATEGORY, new BigDecimal("99.00"));
        assertThat(updated)
                .as("обновлено все строки категории")
                .isEqualTo(3);

        for (Long id : ids) {
            assertThat(price(id))
                    .as("цена строки %s обновлена", id)
                    .isEqualByComparingTo("99.00");
            LocalDateTime after = updatedAt(id);
            assertThat(after)
                    .as("updated_at строки %s обновлён: auditing "
                            + "зафиксировал реальное изменение", id)
                    .isNotNull()
                    .isAfter(before.get(id));
        }
    }
}
