package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioFetchReportService;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Тема 45, кейс 17 (7/10): Fetch join с N+1.
 *
 * Сценарий: отчёт «товар и его категория» по партии товаров
 * ({@code ScenarioFetchReportService.report}). Данные верны, но партия
 * из N товаров собирается 1 + N запросами (по LAZY-категории на
 * строку); мониторинг требует, чтобы вся партия собиралась ОДНИМ
 * prepared statement. Товар без категории обязан остаться в отчёте
 * (null в имени категории).
 *
 * Тест НЕ транзакционный; SQL — Hibernate Statistics.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/repository/ScenarioFetchReportRepository.java
 * и/или src/main/java/com/example/jpalab/service/ScenarioFetchReportService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE17Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ScenarioFetchReportService reportService;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager em;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-17-%'");
        jdbc.update("delete from categories where name like 'T45-17-%'");
    }

    @Test
    void reportLoadsWholeBatchWithSingleQuery() {
        Category alpha = categoryRepository.save(
                Category.builder().name("T45-17-ALPHA").build());
        Category beta = categoryRepository.save(
                Category.builder().name("T45-17-BETA").build());
        productRepository.save(Product.builder()
                .name("T45-17-IN1")
                .price(new BigDecimal("10.00"))
                .stockQuantity(1)
                .category(alpha)
                .build());
        productRepository.save(Product.builder()
                .name("T45-17-IN2")
                .price(new BigDecimal("11.00"))
                .stockQuantity(1)
                .category(alpha)
                .build());
        productRepository.save(Product.builder()
                .name("T45-17-IN3")
                .price(new BigDecimal("12.00"))
                .stockQuantity(1)
                .category(beta)
                .build());
        productRepository.save(Product.builder()
                .name("T45-17-ORPHAN")
                .price(new BigDecimal("13.00"))
                .stockQuantity(1)
                .build());

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();

        List<ScenarioFetchReportService.ProductRow> rows =
                reportService.report("T45-17-");

        assertThat(rows)
                .as("4 строки отчёта; товар без категории — null")
                .extracting(
                        ScenarioFetchReportService.ProductRow::name,
                        ScenarioFetchReportService.ProductRow::categoryName)
                .containsExactlyInAnyOrder(
                        tuple("T45-17-IN1", "T45-17-ALPHA"),
                        tuple("T45-17-IN2", "T45-17-ALPHA"),
                        tuple("T45-17-IN3", "T45-17-BETA"),
                        tuple("T45-17-ORPHAN", null));

        assertThat(statistics.getPrepareStatementCount())
                .as("вся партия собрана одним запросом (1 + N = 3 в дефектном состоянии)")
                .isEqualTo(1);
    }
}
