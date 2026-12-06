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
 * Тема 35, задание 06. Стабильный курсор против «сдвига» OFFSET.
 *
 * Классическая аномалия OFFSET-пагинации: строка, удалённая ДО окна
 * страницы, сдвигает все последующие страницы — уже показанная строка
 * появляется повторно («дубль»), а строка в конце «теряется» до
 * следующей навигации. Keyset-курор этого не имеет: страница закреплена
 * ЗАЧИСЛЕНИЕМ (id &gt; :lastId), а не позицией.
 *
 * Контракт: метод сервиса
 *   Object[] stabilityAfterDelete(String categoryName, Long idToDelete,
 *                                 int offsetPageNumber, Long cursorId, int size)
 * — ОДНА транзакция: (1) keyset-страница после cursorId (задание 02) и
 * OFFSET-страница offsetPageNumber (задание 05) — «до»; (2) физическое
 * удаление товара idToDelete; (3) те же две страницы — «после».
 * Возврат: Object[]{keysetBefore, keysetAfter, offsetBefore, offsetAfter}
 * (каждый — List&lt;Long&gt;).
 *
 * До реализации тест красный: бина 'keysetPaginationService' нет.
 */
@SpringBootTest
class TASK06Test {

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
    @SuppressWarnings("unchecked")
    void stabilityAfterDelete() {
        Category cat = saveCategory(CAT);
        List<Long> all = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            all.add(saveProduct(cat, String.format("T35-P%02d", i), "100"));
        }

        // Удалить ПЕРВЫЙ товар (id все ids), курсор — на 5-м товаре,
        // OFFSET-страница №1 (0-индекс), size = 3.
        Object[] report = capture(() -> TaskTestSupport.invoke(requireService(),
                "stabilityAfterDelete",
                new Class<?>[]{String.class, Long.class, int.class, Long.class, int.class},
                CAT, all.get(0), 1, all.get(4), 3));
        List<String> sql = SqlCapture.statements();

        List<Long> keysetBefore = (List<Long>) report[0];
        List<Long> keysetAfter = (List<Long>) report[1];
        List<Long> offsetBefore = (List<Long>) report[2];
        List<Long> offsetAfter = (List<Long>) report[3];

        // keyset: страница закреплена курсором — удаление до курсора её не трогает
        assertThat(keysetBefore).containsExactly(all.get(5), all.get(6), all.get(7));
        assertThat(keysetAfter)
                .as("keyset стабилен: страница до и после удаления — ОДНА И ТА ЖЕ")
                .isEqualTo(keysetBefore);

        // OFFSET: страница «сдвинулась» влево — строка all.get(4), уже
        // показанная на странице №0, ВТОРИЧНО появилась на странице №1
        assertThat(offsetBefore).containsExactly(all.get(3), all.get(4), all.get(5));
        assertThat(offsetAfter)
                .as("OFFSET-страница сдвинулась: дубль строки предыдущей страницы")
                .containsExactly(all.get(4), all.get(5), all.get(6));
        assertThat(offsetAfter).isNotEqualTo(offsetBefore);

        assertThat(count(sql, "delete from products"))
                .as("один DELETE: " + sql).isEqualTo(1);
        assertThat(count(sql, "select"))
                .as("четыре чтения (2 keyset + 2 offset): " + sql).isGreaterThanOrEqualTo(4);

        // состояние БД: строка физически удалена
        Integer rows = jdbc.queryForObject(
                "select count(*) from products p join categories c on p.category_id = c.id "
                        + "where c.name = ?", Integer.class, CAT);
        assertThat(rows).isEqualTo(9);
        Integer gone = jdbc.queryForObject(
                "select count(*) from products where id = ?", Integer.class, all.get(0));
        assertThat(gone).isZero();
    }
}
