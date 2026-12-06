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
 * Тема 34, задание 01. Провода: конвенция фрагмента {@code <Base>Custom} +
 * {@code <Base>Impl}. Студент создаёт интерфейс ProductRepositoryCustom
 * (сигнатура метода), класс ProductRepositoryImpl (реализация через
 * EntityManager) и добавляет ProductRepositoryCustom в extends
 * ProductRepository. Тест вызывает метод ЧЕРЕЗ прокси ProductRepository —
 * если фрагмент не подключён, у прокси нет такого метода и тест красный.
 *
 * Контракт: метод
 *   long productsInCategory(String categoryName)
 * — количество товаров категории (один JPQL-запрос count в реализации).
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения через репозитории;
 * SQL — SqlCapture. До реализации: AssertionError «метод не найден».
 */
@SpringBootTest
class TASK01Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private Category catA;
    private Category catB;

    @BeforeEach
    void seed() {
        catA = categoryRepository.save(Category.builder().name("T34-A").build());
        catB = categoryRepository.save(Category.builder().name("T34-B").build());
        saveProduct("T34-A1", "10", 1, catA);
        saveProduct("T34-A2", "5", 4, catA);
        saveProduct("T34-A3", "50", 1, catA);
        saveProduct("T34-B1", "25", 1, catB);
        saveProduct("T34-B2", "25", 2, catB);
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
    void fragmentIsWired() {
        Long actual = capture(() -> TaskTestSupport.invoke(productRepository,
                "productsInCategory", new Class<?>[]{String.class}, "T34-A"));
        assertThat(actual).isEqualTo(3L);

        List<String> sql = SqlCapture.statements();
        // ровно ОДИН select (count-запрос с join по категории):
        // фрагмент не должен ходить по товарам по одному
        assertThat(count(sql, "select")).as("ровно 1 SELECT, факт: " + sql).isEqualTo(1);
        assertThat(count(sql, "update")).as("без DML: " + sql).isZero();
    }
}
