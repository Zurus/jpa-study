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
 * Тема 35, задание 08. Обратный составной курсор (цена, id):
 * «предыдущая страница» в порядке (цена ASC, id ASC).
 *
 * Симметрично заданию 07, но в обратную сторону: строки СТРОГО ПЕРЕД
 * парой курсора — дизъюнкция «цена меньше ИЛИ цена равна и id меньше»,
 * выборка по УБЫВАНИЮ (цена DESC, id DESC) с LIMIT, затем разворот
 * результата в привычный возрастающий порядок. Один SELECT.
 *
 * Контракт: метод сервиса
 *   List&lt;Long&gt; pageBeforePrice(String categoryName,
 *                                  BigDecimal beforePrice, Long beforeId, int size)
 * — до size id товаров категории, идущих в порядке (цена, id)
 * непосредственно ПЕРЕД парой (beforePrice, beforeId), в ВОЗРАСТАЮЩЕМ
 * порядке (цена ASC, id ASC).
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK08Test {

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
    void compositeCursorPrevious() {
        Category cat = saveCategory(CAT);
        String[] prices = {"10", "10", "20", "20", "20", "30", "30", "40", "40", "50"};
        List<Long> byPrice = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            byPrice.add(saveProduct(cat, String.format("T35-P%02d", i + 1), prices[i]));
        }
        assertThat(byPrice).as("проверка фикстуры: порядок (цена, id) = порядок создания")
                .isEqualTo(expectedIdsByPrice(CAT));

        // курсор = (30, 2-й из двух «30»): 3 строки непосредственно перед ним
        // — хвост группы «20» + первый «30»; курсорная строка не дублируется
        List<Long> page = capture(() -> TaskTestSupport.invoke(requireService(),
                "pageBeforePrice", new Class<?>[]{String.class, BigDecimal.class, Long.class, int.class},
                CAT, new BigDecimal("30"), byPrice.get(6), 3));
        List<String> sql = SqlCapture.statements();
        assertThat(page)
                .as("3 товара перед курсором в возрастающем (цена, id): без дубля курсора")
                .containsExactly(byPrice.get(3), byPrice.get(4), byPrice.get(5));
        assertThat(count(sql, "select"))
                .as("один обратный запрос + разворот в памяти: " + sql).isEqualTo(1);
        assertThat(count(sql, "offset"))
                .as("OFFSET не используется: " + sql).isZero();

        // курсор на ПЕРВОМ товаре группы «20» — продолжение уходит в группу «10»
        // (ловушка: «price <= :beforePrice» вернёт всю группу «20» включая курсор)
        List<Long> intoPrevGroup = TaskTestSupport.invoke(requireService(),
                "pageBeforePrice", new Class<?>[]{String.class, BigDecimal.class, Long.class, int.class},
                CAT, new BigDecimal("20"), byPrice.get(2), 2);
        assertThat(intoPrevGroup)
                .as("строго перед парой — только группа «10»")
                .containsExactly(byPrice.get(0), byPrice.get(1));

        // курсор на самом первом товаре таблицы — пустая страница
        List<Long> none = TaskTestSupport.invoke(requireService(),
                "pageBeforePrice", new Class<?>[]{String.class, BigDecimal.class, Long.class, int.class},
                CAT, new BigDecimal("10"), byPrice.get(0), 3);
        assertThat(none).isEmpty();
    }
}
