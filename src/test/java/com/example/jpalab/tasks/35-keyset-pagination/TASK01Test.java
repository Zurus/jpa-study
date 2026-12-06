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
 * Тема 35, задание 01. Вход в тему: первая keyset-страница.
 *
 * Keyset-пагинация: страница — это фрагмент ОДНОГО упорядоченного
 * SELECT по уникальному ключу (id — первичный ключ) с LIMIT, без
 * OFFSET и без count-запроса. Первая страница категории — просто
 * первые N товаров категории по возрастанию id.
 *
 * Контракт (см. tasks/35-keyset-pagination/README.md):
 * сервис com.example.jpalab.service.KeysetPaginationService, метод
 *   List&lt;Long&gt; firstPageIds(String categoryName, int size)
 * — id первых {@code size} товаров категории по возрастанию id,
 * один SELECT.
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения через
 * репозитории; SQL — SqlCapture; ожидаемый порядок — native-SELECT.
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK01Test {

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

    private List<Long> expectedIds(String catName, String orderBy) {
        return jdbc.queryForList(
                "select p.id from products p join categories c on p.category_id = c.id "
                        + "where c.name = ? order by " + orderBy,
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
    void firstPage() {
        Category cat = saveCategory(CAT);
        for (int i = 1; i <= 10; i++) {
            saveProduct(cat, String.format("T35-P%02d", i), "100");
        }
        List<Long> all = expectedIds(CAT, "p.id asc");
        assertThat(all).as("фикстура — 10 товаров категории").hasSize(10);

        List<Long> page = capture(() -> TaskTestSupport.invoke(requireService(),
                "firstPageIds", new Class<?>[]{String.class, int.class}, CAT, 3));
        List<String> sql = SqlCapture.statements();

        assertThat(page)
                .as("первая страница — первые 3 товара категории по возрастанию id")
                .containsExactly(all.get(0), all.get(1), all.get(2));
        assertThat(count(sql, "select"))
                .as("ровно один запрос (без count, без OFFSET): " + sql).isEqualTo(1);
        assertThat(count(sql, "offset"))
                .as("в keyset-странице нет OFFSET: " + sql).isZero();
        assertThat(sql)
                .as("стабильный порядок — ORDER BY по уникальному ключу: " + sql)
                .anySatisfy(q -> assertThat(q.toLowerCase()).contains("order by"));

        List<Long> big = TaskTestSupport.invoke(requireService(),
                "firstPageIds", new Class<?>[]{String.class, int.class}, CAT, 50);
        assertThat(big).as("size больше категории — все товары категории").isEqualTo(all);
    }
}
