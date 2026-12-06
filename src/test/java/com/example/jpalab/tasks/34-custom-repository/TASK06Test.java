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
import java.util.Map;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 34, задание 06. «Максимум в каждой группе» — классический случай,
 * когда логика живёт в Java: ОДИН запрос выбирает скалярные кортежи
 * (имя товара, цена, имя категории), дальше группировка по категории и
 * выбор максимума — в коде реализации. ВАЖНО: запрос выбирает скаляры, а не
 * сущности — в fragment-методе без транзакции LAZY-категория на оторванной
 * сущности недоступна (см. README темы: «фрагмент без транзакции»).
 *
 * Контракт: метод
 *   Map&lt;String, String&gt; mostExpensiveProductPerCategory()
 * — имя категории ⇒ имя самого дорогого товара; при равенстве цен —
 * лексикографически меньшее имя; пустая категория в ответ не попадает.
 *
 * Фикстура: A: max 50 ⇒ T34-A3; B: 25 = 25 (связка) ⇒ меньшее имя T34-B1;
 * C: пуста ⇒ нет ключа.
 */
@SpringBootTest
class TASK06Test {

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
    void maxPerGroupInJava() {
        @SuppressWarnings("unchecked")
        Map<String, String> result = capture(() ->
                TaskTestSupport.invoke(productRepository,
                        "mostExpensiveProductPerCategory", new Class<?>[0], new Object[0]));

        assertThat(result)
                .containsEntry("T34-A", "T34-A3")
                .containsEntry("T34-B", "T34-B1") // связка 25 = 25: меньшее имя
                .doesNotContainKey("T34-C")       // пустая категория не в ответе
                .hasSize(2);

        List<String> sql = SqlCapture.statements();
        // один запрос на ВСЕ товары — группировка в Java, не по категории в цикле
        assertThat(count(sql, "select")).as("ровно 1 SELECT, факт: " + sql).isEqualTo(1);
    }
}
