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
 * Тема 34, задание 05. Нативный запрос ВНУТРИ реализации: em.createNativeQuery
 * с ИМЕНАМИ КОЛОНОК (stock_quantity, category_id), а не атрибутами сущности,
 * и арифметикой в чистом SQL. Тема 03 знала nativeQuery=true в @Query на
 * интерфейсе; здесь же SQL-строка рождается и исполняется в коде фрагмента.
 *
 * Контракт: метод
 *   List&lt;String&gt; productNamesOrderedBySqlValue(String categoryName)
 * — имена товаров категории, отсортированные по price * stock_quantity desc,
 * тай-брейк name asc; реализация — em.createNativeQuery (один SELECT).
 *
 * Фикстура T34-A: A3 = 50*1, A2 = 5*4 = 20, A1 = 10*1 = 10 ⇒ [A3, A2, A1].
 */
@SpringBootTest
class TASK05Test {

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
    void nativeQueryInsideImplementation() {
        @SuppressWarnings("unchecked")
        List<String> names = capture(() -> TaskTestSupport.invoke(productRepository,
                "productNamesOrderedBySqlValue", new Class<?>[]{String.class}, "T34-A"));
        assertThat(names).containsExactly("T34-A3", "T34-A2", "T34-A1");

        List<String> sql = SqlCapture.statements();
        assertThat(count(sql, "select")).as("один запрос, факт: " + sql).isEqualTo(1);
        // нативный JOIN таблиц (а не только сущности) — признак createNativeQuery
        assertThat(count(sql, "join categories")).as("join таблиц в SQL: " + sql).isEqualTo(1);
    }
}
