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
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 35, задание 07. Составной курсор (цена, id): стабильный порядок
 * по НЕУНИКАЛЬНОМУ ключу сортировки.
 *
 * Реальные списки сортируются по цене, а не по id — а цена НЕ уникальна.
 * Курсор «строго после» для пары (цена, id) — дизъюнкция: цена больше
 * ИЛИ цена равна и id больше. Тогда товары с равной цене не теряются и
 * не дублируются на границе страниц.
 *
 * Контракт: метод сервиса
 *   List&lt;Long&gt; pageAfterPrice(String categoryName,
 *                               BigDecimal lastPrice, Long lastId, int size)
 * — страница в порядке (цена ASC, id ASC) СТРОГО ПОСЛЕ пары курсора,
 * не больше size строк; lastPrice == null — первая страница.
 * Один SELECT.
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK07Test {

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

    private List<Long> expectedIdsByPrice(String catName) {
        return jdbc.queryForList(
                "select p.id from products p join categories c on p.category_id = c.id "
                        + "where c.name = ? order by p.price asc, p.id asc",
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
    void compositeCursorNext() {
        Category cat = saveCategory(CAT);
        // цены: 10, 10, 20, 20, 20, 30, 30, 40, 40, 50 — группы равных цен
        String[] prices = {"10", "10", "20", "20", "20", "30", "30", "40", "40", "50"};
        List<Long> byPrice = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            // порядок создания = порядок (цена ASC, id ASC)
            byPrice.add(saveProduct(cat, String.format("T35-P%02d", i + 1), prices[i]));
        }
        assertThat(byPrice).as("проверка фикстуры: порядок (цена, id) = порядок создания")
                .isEqualTo(expectedIdsByPrice(CAT));

        // null-курсор — первая страница в порядке (цена, id)
        List<Long> first = capture(() -> TaskTestSupport.invoke(requireService(),
                "pageAfterPrice", new Class<?>[]{String.class, BigDecimal.class, Long.class, int.class},
                CAT, null, null, 4));
        List<String> sql = SqlCapture.statements();
        assertThat(first).containsExactly(byPrice.get(0), byPrice.get(1), byPrice.get(2), byPrice.get(3));
        assertThat(count(sql, "select"))
                .as("ровно один запрос: " + sql).isEqualTo(1);
        assertThat(count(sql, "offset"))
                .as("OFFSET не используется: " + sql).isZero();

        // курсор СРЕДИ группы равных цен (2-й из трёх «20»):
        // продолжение не должно терять строки той же цены
        // (ловушка: «price > :lastPrice» теряет третью «20»)
        List<Long> midGroup = TaskTestSupport.invoke(requireService(),
                "pageAfterPrice", new Class<?>[]{String.class, BigDecimal.class, Long.class, int.class},
                CAT, new BigDecimal("20"), byPrice.get(3), 4);
        assertThat(midGroup)
                .as("продолжение внутри группы равных цен — без потерь и дублей")
                .containsExactly(byPrice.get(4), byPrice.get(5), byPrice.get(6), byPrice.get(7));

        // курсор на КРАЮ группы (3-я из трёх «20») — продолжение
        // уходит в следующую цену (ловушка: «price >= :lastPrice»
        // возвращает всю группу заново)
        List<Long> groupEnd = TaskTestSupport.invoke(requireService(),
                "pageAfterPrice", new Class<?>[]{String.class, BigDecimal.class, Long.class, int.class},
                CAT, new BigDecimal("20"), byPrice.get(4), 4);
        assertThat(groupEnd)
                .as("продолжение после края группы — со следующей цены, без повтора группы")
                .containsExactly(byPrice.get(5), byPrice.get(6), byPrice.get(7), byPrice.get(8));
    }
}
