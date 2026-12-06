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
 * Тема 35, задание 02. Следующая страница по курсору: WHERE id &gt; :lastId.
 *
 * Курсор — это id последней строки предыдущей страницы. Страница —
 * те товары категории, чей id СТРОГО БОЛЬШЕ курсора, по возрастанию
 * id, не больше size строк. Курсор null — первая страница.
 * Курсор за концом таблицы — пустая страница (не ошибка).
 *
 * Контракт: метод сервиса
 *   List&lt;Long&gt; pageAfterId(String categoryName, Long lastId, int size)
 * — один SELECT.
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK02Test {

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
    void pageAfterCursor() {
        Category cat = saveCategory(CAT);
        for (int i = 1; i <= 10; i++) {
            saveProduct(cat, String.format("T35-P%02d", i), "100");
        }
        List<Long> all = expectedIds(CAT);

        // курсор = 5-й товар: страница начинается со СТРОГО БОЛЬШЕГО id
        List<Long> page = capture(() -> TaskTestSupport.invoke(requireService(),
                "pageAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(4), 3));
        List<String> sql = SqlCapture.statements();

        assertThat(page)
                .as("страница после курсора: товары 6-8, курсорная строка в страницу не входит")
                .containsExactly(all.get(5), all.get(6), all.get(7));
        assertThat(count(sql, "select"))
                .as("ровно один запрос: " + sql).isEqualTo(1);
        assertThat(count(sql, "offset"))
                .as("в keyset-странице нет OFFSET: " + sql).isZero();
        assertThat(sql)
                .as("предикат курсора (id > :lastId): " + sql)
                .anySatisfy(q -> assertThat(q.toLowerCase()).contains(">"));

        // курсор на последнем товаре — пустая страница, без исключений
        List<Long> atTail = TaskTestSupport.invoke(requireService(),
                "pageAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(9), 3);
        assertThat(atTail).as("курсор за концом — пустая страница").isEmpty();

        // после курсора меньше строк, чем size — страница короче
        List<Long> shorter = TaskTestSupport.invoke(requireService(),
                "pageAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(7), 3);
        assertThat(shorter).containsExactly(all.get(8), all.get(9));
    }
}
