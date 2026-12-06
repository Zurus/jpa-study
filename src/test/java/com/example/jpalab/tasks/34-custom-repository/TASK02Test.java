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
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 34, задание 02. Выражение в ORDER BY: фрагмент позволяет заказать
 * сортировку по ВЫЧИСЛЕННОМУ выражению (price * stockQuantity — «стоимость
 * остатка»), что невозможно выразить ни derived-именем, ни @Query-примитивом
 * темы 02 (там только готовый JPQL-шаблон; здесь запрос собирается в коде).
 *
 * Контракт: метод
 *   List&lt;Product&gt; topByStockValue(String categoryName, int limit)
 * — топ-«limit» товаров категории по стоимости остатка desc, тай-брейк
 * name asc; реализация — один HQL-запрос с setMaxResults.
 *
 * Фикстура категории T34-A: A1 = 10*1 = 10, A2 = 5*4 = 20, A3 = 50*1 = 50.
 * top2 ⇒ [A3, A2].
 */
@SpringBootTest
class TASK02Test {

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
    void orderByComputedExpression() {
        @SuppressWarnings("unchecked")
        List<Product> top = capture(() -> TaskTestSupport.invoke(productRepository,
                "topByStockValue", new Class<?>[]{String.class, int.class}, "T34-A", 2));

        List<String> names = top.stream().map(Product::getName).collect(Collectors.toList());
        // стоимость остатка: A3 = 50, A2 = 20, A1 = 10 ⇒ топ-2 = [A3, A2]
        assertThat(names).containsExactly("T34-A3", "T34-A2");

        List<String> sql = SqlCapture.statements();
        assertThat(count(sql, "select")).as("один запрос, факт: " + sql).isEqualTo(1);
        assertThat(count(sql, "order by")).as("сортировка в SQL: " + sql).isEqualTo(1);
    }
}
