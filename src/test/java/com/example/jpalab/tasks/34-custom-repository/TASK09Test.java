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
 * Тема 34, задание 09. Двухфазный паттерн «агрегат → детали»: фаза 1 —
 * GROUP BY-запрос считает стоимость остатка по каждой категории (кортежи
 * id + сумма); фаза 2 — по наивысшей сумме Java запрашивает ПОЛНЫЕ сущности
 * товаров этой категории. Классический случай, когда один запрос не может
 * и «решить» задачу, и отдать полный граф сущностей — поэтому логика
 * разбивается на две фазы в коде фрагмента.
 *
 * Контракт: метод
 *   List&lt;Product&gt; productsOfRichestCategory()
 * — товары категории с максимальной sum(price * stockQuantity),
 *   отсортированные по имени asc; пусто, если товаров нет вообще.
 *
 * Фикстура: A = 80 (A1, A2, A3), B = 75 ⇒ богаче A ⇒ [A1, A2, A3].
 */
@SpringBootTest
class TASK09Test {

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
    void aggregateThenDetails() {
        @SuppressWarnings("unchecked")
        List<Product> result = capture(() ->
                TaskTestSupport.invoke(productRepository,
                        "productsOfRichestCategory", new Class<?>[0], new Object[0]));

        List<String> names = result.stream().map(Product::getName).collect(Collectors.toList());
        assertThat(names).containsExactly("T34-A1", "T34-A2", "T34-A3");

        List<String> sql = SqlCapture.statements();
        // фаза 1 — group by; фаза 2 — выборка товаров победителя
        assertThat(count(sql, "select")).as("ровно 2 SELECT, факт: " + sql).isEqualTo(2);
        assertThat(count(sql, "group by")).as("фаза 1 агрегирует: " + sql).isEqualTo(1);
    }
}
