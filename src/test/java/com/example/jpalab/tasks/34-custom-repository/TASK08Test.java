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
 * Тема 34, задание 08. Агрегат + бизнес-скан в коде: ОДИН GROUP BY-запрос
 * возвращает кортежи (id категории, сумма стоимости остатка), дальше Java
 * идёт по группам В ПОРЯДКЕ id и останавливается на первой, чья сумма
 * достаточна (ранний выход — логика «первая подходящая» живёт в коде,
 * а не в SQL).
 *
 * Контракт: метод
 *   Long findCategoryIdByTotalValueAtLeast(BigDecimal totalValue)
 * — id первой (по возрастанию id) категории, у которой
 *   sum(price * stockQuantity) &gt;= totalValue;
 *   null, если такой категории нет.
 *
 * Фикстура: T34-A (id меньше, создана первой) = 80; T34-B = 75.
 *   порог 76  ⇒ A (80 &gt;= 76);
 *   порог 81  ⇒ null (ни 80, ни 75 не проходят);
 *   порог 75  ⇒ A (первая по id, хотя и B проходит).
 */
@SpringBootTest
class TASK08Test {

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
    void groupByThenScanInJava() {
        Long idAt76 = capture(() -> TaskTestSupport.invoke(productRepository,
                "findCategoryIdByTotalValueAtLeast", new Class<?>[]{BigDecimal.class},
                new BigDecimal("76")));
        assertThat(idAt76).isEqualTo(catA.getId());

        List<String> sql = SqlCapture.statements();
        assertThat(count(sql, "select")).as("ровно 1 SELECT, факт: " + sql).isEqualTo(1);
        assertThat(count(sql, "group by")).as("агрегация в SQL: " + sql).isEqualTo(1);

        // порог выше обеих сумм: null, не исключение
        Long idAt81 = TaskTestSupport.invoke(productRepository,
                "findCategoryIdByTotalValueAtLeast", new Class<?>[]{BigDecimal.class},
                new BigDecimal("81"));
        assertThat(idAt81).isNull();

        // порог проходит и A, и B — возвращаем ПЕРВУЮ по id (A)
        Long idAt75 = TaskTestSupport.invoke(productRepository,
                "findCategoryIdByTotalValueAtLeast", new Class<?>[]{BigDecimal.class},
                new BigDecimal("75"));
        assertThat(idAt75).isEqualTo(catA.getId());
    }
}
