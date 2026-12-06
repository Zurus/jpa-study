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
 * Тема 35, задание 10. Финал: «глубокая» страница (deep link) —
 * сравнение с OFFSET/Pageable в одном методе.
 *
 * Keyset-пагинация сильна в последовательной навигации, но «перепрыгнуть
 * на N-ю страницу» без сканирования не умеет — в реальном коде это
 * гибридный паттерн: РОВНО ОДИН разовой OFFSET-«се́йк» накурсор
 * (id последней строки предыдущей страницы), а сама страница — keyset
 * выборка id &gt; :cursor БЕЗ OFFSET. Результат обязан совпадать с
 * чистой LIMIT/OFFSET-страницей.
 *
 * Контракт: метод сервиса
 *   List&lt;Long&gt; keysetDeepPage(String categoryName, int zeroBasedPage, int size)
 * — id товаров категории, составляющие OFFSET-страницу zeroBasedPage
 * (0-индекс), вычисленные keyset-выборкой данных (см. выше).
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK10Test {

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

    private List<Long> expectedIdsAsc(String catName) {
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
    void deepPageEqualsOffsetPage() {
        Category cat = saveCategory(CAT);
        for (int i = 1; i <= 10; i++) {
            saveProduct(cat, String.format("T35-P%02d", i), "100");
        }
        List<Long> all = expectedIdsAsc(CAT);

        // OFFSET-страница №2 (0-индекс), size 3 — позиции 7-9
        int page = 2;
        int size = 3;
        List<Long> expected = List.of(all.get(page * size), all.get(page * size + 1), all.get(page * size + 2));

        List<Long> actual = capture(() -> TaskTestSupport.invoke(requireService(),
                "keysetDeepPage", new Class<?>[]{String.class, int.class, int.class},
                CAT, page, size));
        List<String> sql = SqlCapture.statements();

        assertThat(actual)
                .as("keyset-глубокая страница == OFFSET-страница №2")
                .containsExactlyElementsOf(expected);

        assertThat(count(sql, "select"))
                .as("seek + keyset-выборка данных: " + sql).isGreaterThanOrEqualTo(2);
        assertThat(count(sql, "offset"))
                .as("OFFSET — только в разовом seek, не больше одного: " + sql)
                .isLessThanOrEqualTo(1);
        String last = sql.get(sql.size() - 1);
        assertThat(last.toLowerCase())
                .as("данные страницы выбираются keyset-выборкой, без OFFSET: " + last)
                .doesNotContain("offset");
        assertThat(sql)
                .as("курсорный предикат (id > :cursor) присутствует: " + sql)
                .anySatisfy(q -> assertThat(q.toLowerCase()).contains(">"));

        // страница №0 — без seek: чисто keyset-первая страница
        List<Long> first = TaskTestSupport.invoke(requireService(),
                "keysetDeepPage", new Class<?>[]{String.class, int.class, int.class},
                CAT, 0, 3);
        assertThat(first).containsExactly(all.get(0), all.get(1), all.get(2));
    }
}
