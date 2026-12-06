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
 * Тема 35, задание 03. hasNext БЕЗ count — «лишняя строка».
 *
 * Keyset-страница не знает «всего страниц» — total считать не за что
 * (и не нужно). Есть ли следующая страница после курсора, определяется
 * механикой Slice: взять size + 1 строк после курсора; если получилось
 * БОЛЬШЕ size — за страницей есть ещё строки. Один SELECT, без count.
 *
 * Контракт: метод сервиса
 *   boolean hasNextAfterId(String categoryName, Long lastId, int size)
 * — lastId == null — «есть ли страницы после первой».
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK03Test {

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
    void hasNextByExtraRow() {
        Category cat = saveCategory(CAT);
        for (int i = 1; i <= 10; i++) {
            saveProduct(cat, String.format("T35-P%02d", i), "100");
        }
        List<Long> all = expectedIds(CAT);

        // после курсора 5 строк, size = 3 — следующая страница ЕСТЬ
        Boolean more = capture(() -> TaskTestSupport.invoke(requireService(),
                "hasNextAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(4), 3));
        List<String> sql = SqlCapture.statements();
        assertThat(more).as("5 строк после курсора при size 3 — true").isTrue();
        assertThat(count(sql, "select"))
                .as("один запрос (механика «лишней строки»): " + sql).isEqualTo(1);
        assertThat(count(sql, "count"))
                .as("count-запроса нет: " + sql).isZero();
        assertThat(count(sql, "offset"))
                .as("OFFSET не используется: " + sql).isZero();

        // ровно size строк после курсора — дальнейших страниц НЕТ
        Boolean exact = TaskTestSupport.invoke(requireService(),
                "hasNextAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(6), 3);
        assertThat(exact).as("ровно 3 строки после курсора — false").isFalse();

        // ничего после курсора — false
        Boolean none = TaskTestSupport.invoke(requireService(),
                "hasNextAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, all.get(9), 3);
        assertThat(none).isFalse();

        // null-курсор — от начала таблицы
        Boolean fromStartFull = TaskTestSupport.invoke(requireService(),
                "hasNextAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, null, 10);
        assertThat(fromStartFull).as("10 товаров, size 10 — всё помещается в одну страницу").isFalse();
        Boolean fromStartPartial = TaskTestSupport.invoke(requireService(),
                "hasNextAfterId", new Class<?>[]{String.class, Long.class, int.class},
                CAT, null, 9);
        assertThat(fromStartPartial).isTrue();
    }
}
