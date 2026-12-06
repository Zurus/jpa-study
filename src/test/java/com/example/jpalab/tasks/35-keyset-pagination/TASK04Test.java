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
 * Тема 35, задание 04. Предыдущая страница — обратное направление.
 *
 * «Предыдущая страница» в keyset-пагинации — это не OFFSET назад,
 * а обратный запрос: строки СТРОГО ПЕРЕД курсором (id &lt; :beforeId),
 * по УБЫВАНИЮ id, не больше size, затем результат разворачивается в
 * привычный (возрастающий) порядок. Один SELECT.
 *
 * Контракт: метод сервиса
 *   List&lt;Long&gt; pageBeforeId(String categoryName, Long beforeId, int size)
 * — id товаров, идущих в порядке id непосредственно перед beforeId,
 * в ВОЗРАСТАЮЩЕМ порядке (как и «следующие» страницы).
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK04Test {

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
    void pageBeforeCursor() {
        Category cat = saveCategory(CAT);
        for (int i = 1; i <= 10; i++) {
            saveProduct(cat, String.format("T35-P%02d", i), "100");
        }
        List<Long> all = expectedIds(CAT);

        // курсор = 8-й товар: 3 строки непосредственно перед ним,
        // результат — в возрастающем порядке (как «следующая» страница)
        List<Long> page = capture(() -> TaskTestSupport.invoke(requireService(),
                "pageBeforeId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(7), 3));
        List<String> sql = SqlCapture.statements();

        assertThat(page)
                .as("3 товара перед курсором, в возрастающем порядке")
                .containsExactly(all.get(4), all.get(5), all.get(6));
        assertThat(count(sql, "select"))
                .as("один запрос (обратная выборка + разворот в памяти): " + sql)
                .isEqualTo(1);
        assertThat(count(sql, "offset"))
                .as("OFFSET не используется: " + sql).isZero();

        // перед курсором меньше строк, чем size — все, что есть
        List<Long> few = TaskTestSupport.invoke(requireService(),
                "pageBeforeId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(3), 5);
        assertThat(few).containsExactly(all.get(0), all.get(1), all.get(2));

        // курсор на первом товаре — пустая страница
        List<Long> none = TaskTestSupport.invoke(requireService(),
                "pageBeforeId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(0), 3);
        assertThat(none).isEmpty();
    }
}
