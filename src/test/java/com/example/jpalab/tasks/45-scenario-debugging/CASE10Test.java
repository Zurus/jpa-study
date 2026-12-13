package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 10 (10/10): проекция с LAZY-полем.
 *
 * Сценарий: плоский отчёт «товар и его категория» по партии товаров;
 * имена категорий собираются сразу после возврата запроса, вне
 * долгоживущей транзакции. {@code ScenarioProductReportService.
 * categoryNamesOfProducts} падает (LAZY-связь в проекции нельзя читать
 * после закрытия сессии) либо делает по запросу на строку.
 *
 * Контракт: отчёт = ровно ОДИН SELECT (prepared statement), строка
 * товара без категории даёт null в списке имён.
 *
 * Тест НЕ транзакционный.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/repository/
 * ScenarioProductReportRepository.java и/или
 * src/main/java/com/example/jpalab/service/ScenarioProductReportService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE10Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    @PersistenceContext
    private EntityManager em;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-10-%'");
        jdbc.update("delete from categories where name like 'T45-10-%'");
    }

    @Test
    void flatReportReadsCategoryNamesWithoutLazyAccess() {
        Category category = categoryRepository.save(
                Category.builder().name("T45-10-ALPHA").build());

        for (int i = 1; i <= 2; i++) {
            productRepository.save(Product.builder()
                    .name("T45-10-IN" + i)
                    .price(new BigDecimal("10.00"))
                    .stockQuantity(1)
                    .category(category)
                    .build());
        }
        productRepository.save(Product.builder()
                .name("T45-10-ORPHAN")
                .price(new BigDecimal("20.00"))
                .stockQuantity(1)
                .build());

        Object service = applicationContext.getBean("scenarioProductReportService");

        Statistics statistics = em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();

        List<String> names = TaskTestSupport.invoke(service, "categoryNamesOfProducts",
                new Class<?>[]{String.class}, "T45-10-%");

        assertThat(names)
                .as("3 строки отчёта; товар без категории даёт null")
                .containsExactlyInAnyOrder("T45-10-ALPHA", "T45-10-ALPHA", null);

        assertThat(statistics.getPrepareStatementCount())
                .as("плоский отчёт выполняется одним SELECT")
                .isEqualTo(1);
    }
}
