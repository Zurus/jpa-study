package com.example.jpalab.tasks.t35;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 35, задание 05. OFFSET-«близнец»: глубокая страница LIMIT + OFFSET.
 *
 * Контраст с заданиями 01–04: страница по НОМЕРУ — это LIMIT + OFFSET.
 * База должна отсканировать и ПРОПУСТИТЬ page*size строк — на больших
 * таблицах это и есть «проблема OFFSET». Это метод-эталон «плохого»
 * способа: результат тот же, но SQL-подпись — OFFSET (задание 06
 * сравнит устойчивость обоих способов).
 *
 * Контракт: метод сервиса
 *   List&lt;Long&gt; offsetPageIds(String categoryName, int zeroBasedPage, int size)
 * — страница по номеру (0-индекс) товаров категории по возрастанию id;
 * страница за концом таблицы — пустой список. Один SELECT.
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK05Test {

    private static final String CAT = "T35-CAT";

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from products where name like 'T35-%'");
        jdbc.execute("delete from categories where name like 'T35-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("keysetPaginationService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'keysetPaginationService'. Создайте @Service "
                    + "com.example.jpalab.service.KeysetPaginationService в src/main/java "
                    + "(контракт — README темы 35).", e);
        }
    }

    private Category saveCategory(String name) {
        return categoryRepository.save(Category.builder().name(name).build());
    }

    private Long saveProduct(Category cat, String name, String price) {
        return productRepository.save(Product.builder()
                .name(name)
                .price(new BigDecimal(price))
                .stockQuantity(1)
                .category(cat)
                .build()).getId();
    }

    private List<Long> expectedIds(String catName) {
        return jdbc.queryForList(
                "select p.id from products p join categories c on p.category_id = c.id "
                        + "where c.name = ? order by p.id asc",
                Long.class, catName);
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
    void offsetTwin() {
        Category cat = saveCategory(CAT);
        for (int i = 1; i <= 10; i++) {
            saveProduct(cat, String.format("T35-P%02d", i), "100");
        }
        List<Long> all = expectedIds(CAT);

        List<Long> first = capture(() -> TaskTestSupport.invoke(requireService(),
                "offsetPageIds", new Class<?>[]{String.class, int.class, int.class},
                CAT, 0, 3));
        List<String> sql = SqlCapture.statements();

        assertThat(first).as("страница 0 — первые 3 товара").containsExactly(all.get(0), all.get(1), all.get(2));
        assertThat(count(sql, "select"))
                .as("ровно один запрос: " + sql).isEqualTo(1);
        assertThat(count(sql, "offset"))
                .as("подпись метода — LIMIT + OFFSET: " + sql).isEqualTo(1);

        List<Long> third = TaskTestSupport.invoke(requireService(),
                "offsetPageIds", new Class<?>[]{String.class, int.class, int.class},
                CAT, 2, 3);
        assertThat(third).as("страница 2 (0-индекс) — товары 7-9")
                .containsExactly(all.get(6), all.get(7), all.get(8));

        // страница за концом таблицы — пустой список, без исключений
        List<Long> past = TaskTestSupport.invoke(requireService(),
                "offsetPageIds", new Class<?>[]{String.class, int.class, int.class},
                CAT, 5, 3);
        assertThat(past).isEmpty();
    }
}
