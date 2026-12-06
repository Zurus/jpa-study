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
 * Тема 34, задание 04. Композиция двух запросов в коде: сначала вычислить
 * среднюю цену категории, затем выбрать имена товаров с ценой СТРОГО выше
 * среднего. Один запрос с подзапросом это тоже умеет, но смысл задания —
 * показать, что фрагмент склеивает несколько запросов и передаёт результат
 * первого как параметр второго.
 *
 * Контракт: метод
 *   List&lt;String&gt; productNamesAboveCategoryAverage(String categoryName)
 * — два SELECT-а: (1) avg по категории, (2) имена с price &gt; avg.
 * Категория без товаров ⇒ пустой список (не исключение).
 *
 * Фикстура: T34-A: 10, 5, 50 ⇒ avg = 21.67 ⇒ выше: только A3 (50).
 * T34-B: 25, 25 ⇒ avg = 25 ⇒ строго выше: никто ⇒ пусто.
 */
@SpringBootTest
class TASK04Test {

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
    void twoStepAverageFilter() {
        @SuppressWarnings("unchecked")
        List<String> aboveA = capture(() -> TaskTestSupport.invoke(productRepository,
                "productNamesAboveCategoryAverage", new Class<?>[]{String.class}, "T34-A"));
        // avg = 21.67: строго выше — только A3 (50)
        assertThat(aboveA).containsExactly("T34-A3");

        List<String> sql = SqlCapture.statements();
        // ровно два SELECT: средний считается отдельным запросом
        assertThat(count(sql, "select")).as("ровно 2 SELECT, факт: " + sql).isEqualTo(2);
        // первый из них — агрегат avg
        String first = sql.get(0).toLowerCase();
        assertThat(first).as("первый запрос считает avg: " + first).contains("avg");

        // категория, где все цены равны среднему: пусто
        @SuppressWarnings("unchecked")
        List<String> aboveB = TaskTestSupport.invoke(productRepository,
                "productNamesAboveCategoryAverage", new Class<?>[]{String.class}, "T34-B");
        assertThat(aboveB).isEmpty();

        // пустая категория: не исключение, а пустой список
        @SuppressWarnings("unchecked")
        List<String> aboveC = TaskTestSupport.invoke(productRepository,
                "productNamesAboveCategoryAverage", new Class<?>[]{String.class}, "T34-C");
        assertThat(aboveC).isEmpty();
    }
}
