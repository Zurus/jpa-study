package com.example.jpalab.tasks.t34;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 34, задание 03. Скалярная агрегатная проекция с арифметикой:
 * sum(price * stockQuantity) — «стоимость остатка» категории. Ни derived,
 * ни обычный @Query темы 02 (скалярный sum по простому полю) такое не дают:
 * арифметическое выражение внутри агрегата живёт в HQL, который пишется
 * в коде фрагмента.
 *
 * Контракт: метод
 *   BigDecimal totalStockValue(String categoryName)
 * — сумма стоимости остатка; пустая категория ⇒ 0 (coalesce), не null.
 *
 * Фикстура: T34-A = 10 + 20 + 50 = 80; T34-B = 25 + 50 = 75; T34-C пуста = 0.
 */
@SpringBootTest
class TASK03Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        Category a = categoryRepository.save(Category.builder().name("T34-A").build());
        Category b = categoryRepository.save(Category.builder().name("T34-B").build());
        categoryRepository.save(Category.builder().name("T34-C").build());
        saveProduct("T34-A1", "10", 1, a);
        saveProduct("T34-A2", "5", 4, a);
        saveProduct("T34-A3", "50", 1, a);
        saveProduct("T34-B1", "25", 1, b);
        saveProduct("T34-B2", "25", 2, b);
    }

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from products where name like 'T34-%'");
        jdbc.execute("delete from categories where name like 'T34-%'");
    }

    private void saveProduct(String name, String price, int stock, Category c) {
        productRepository.save(Product.builder()
                .name(name).price(new BigDecimal(price))
                .stockQuantity(stock).category(c).build());
    }

    private <T> T capture(Supplier<T> action) {
        SqlCapture.start();
        try {
            return action.get();
        } finally {
            SqlCapture.stop();
        }
    }

    private long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    void scalarAggregateWithArithmetic() {
        BigDecimal totalA = capture(() -> TaskTestSupport.invoke(productRepository,
                "totalStockValue", new Class<?>[]{String.class}, "T34-A"));
        assertThat(totalA).isEqualByComparingTo(new BigDecimal("80"));

        List<String> sql = SqlCapture.statements();
        assertThat(count(sql, "select")).as("один запрос, факт: " + sql).isEqualTo(1);
        assertThat(count(sql, "sum")).as("агрегат sum в SQL: " + sql).isEqualTo(1);

        BigDecimal totalB = TaskTestSupport.invoke(productRepository,
                "totalStockValue", new Class<?>[]{String.class}, "T34-B");
        assertThat(totalB).isEqualByComparingTo(new BigDecimal("75"));

        // пустая категория: 0, а не null
        BigDecimal totalC = TaskTestSupport.invoke(productRepository,
                "totalStockValue", new Class<?>[]{String.class}, "T34-C");
        assertThat(totalC).isNotNull();
        assertThat(totalC).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
