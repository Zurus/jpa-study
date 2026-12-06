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
 * Тема 35, задание 09. Полная стабильная итерация: «бесконечная
 * прокрутка» до конца без дублей и потерь.
 *
 * Главная гарантия keyset-пагинации: если пройтись по категории
 * СТРОГО по курсору (следующая страница всегда «строго после»
 * последней строки предыдущей), каждый товар встретится РОВНО ОДИН
 * РАЗ — даже когда ключ сортировки (цена) не уникален и группы
 * равных цен пересекают границы страниц. OFFSET-проход при тех же
 * данных гарантированно где-то задвоит или пропустит.
 *
 * Контракт: метод сервиса
 *   List&lt;Long&gt; allIdsByPriceIteration(String categoryName, int size)
 * — итерация категории в порядке (цена ASC, id ASC) keyset-курсором
 * (механика задания 07) от первой страницы до конца; возврат — все id
 * в порядке итерации (каждый товар ровно один раз).
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK09Test {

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
    void fullStableIteration() {
        Category cat = saveCategory(CAT);
        // 11 товаров, группы равных цен пересекают границы страниц size = 4
        String[] prices = {"10", "10", "10", "20", "20", "20", "20", "20", "30", "30", "40"};
        List<Long> byPrice = new ArrayList<>();
        for (int i = 0; i < prices.length; i++) {
            byPrice.add(saveProduct(cat, String.format("T35-P%02d", i + 1), prices[i]));
        }
        assertThat(byPrice).as("проверка фикстуры: порядок (цена, id) = порядок создания")
                .isEqualTo(expectedIdsByPrice(CAT));

        List<Long> iterated = capture(() -> TaskTestSupport.invoke(requireService(),
                "allIdsByPriceIteration", new Class<?>[]{String.class, int.class}, CAT, 4));
        List<String> sql = SqlCapture.statements();

        // каждый товар РОВНО один раз, в порядке (цена ASC, id ASC):
        // ни дублей на границах страниц, ни потерь внутри групп равных цен
        assertThat(iterated)
                .as("полная итерация без дублей и потерь (11 товаров, 3 страницы)")
                .containsExactlyElementsOf(byPrice);
        assertThat(iterated).hasSize(11);

        assertThat(count(sql, "offset"))
                .as("итерация идёт по курсорам, без OFFSET: " + sql).isZero();
        assertThat(count(sql, "select"))
                .as("по одному запросу на страницу: " + sql).isGreaterThanOrEqualTo(3);
        assertThat(sql)
                .as("курсорные предикаты присутствуют: " + sql)
                .anySatisfy(q -> assertThat(q.toLowerCase()).contains(">"));
    }
}
