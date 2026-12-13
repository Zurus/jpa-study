package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.service.ScenarioCategoryReportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 23 (3/10): N+1 при выводе списка категорий.
 *
 * Сценарий: {@code ScenarioCategoryReportService.categoryProductCounts}
 * выводит список «категория → число товаров». Сейчас для КАЖДОЙ
 * категории отдельно читается её ленивая коллекция товаров: 1 SELECT по
 * категориям + по 1 SELECT на категорию (N+1).
 *
 * До исправления тест красный: отчёт собирается N+1 запросами. Исправь
 * (src/main/java/com/example/jpalab/service/ScenarioCategoryReportService.java)
 * так, чтобы отчёт собирался одним запросом, а числа товаров остались
 * верными. Тест менять нельзя.
 */
@SpringBootTest
class CASE23Test {

    private static final String[] CATEGORIES = {"T45-23-C0", "T45-23-C1", "T45-23-C2"};

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ScenarioCategoryReportService reportService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-23%'");
        jdbc.update("delete from categories where name like 'T45-23%'");
    }

    @Test
    void categoryReportIsBuiltWithSingleQuery() {
        for (String categoryName : CATEGORIES) {
            Category category = Category.builder().name(categoryName).build();
            for (int i = 0; i < 2; i++) {
                Product product = Product.builder()
                        .name(categoryName + "-P" + i)
                        .price(BigDecimal.ONE)
                        .stockQuantity(1)
                        .category(category)
                        .build();
                category.getProducts().add(product);
            }
            categoryRepository.save(category); // каскадно сохраняются товары
        }

        List<String> sql;
        Map<String, Long> report;
        SqlCapture.start();
        try {
            report = reportService.categoryProductCounts();
        } finally {
            SqlCapture.stop();
        }
        sql = SqlCapture.statements();

        for (String categoryName : CATEGORIES) {
            assertThat(report.get(categoryName))
                    .as("число товаров в категории %s", categoryName)
                    .isEqualTo(2L);
        }

        long productLazySelects = sql.stream()
                .filter(q -> q.toLowerCase().matches("(?s).*\\bfrom\\s+products\\s.*"))
                .count();
        assertThat(productLazySelects)
                .as("отчёт по 3 категориям должен собираться одним запросом, "
                        + "а не ленивой загрузкой товаров для каждой категории (N+1)")
                .isEqualTo(0);
    }
}
