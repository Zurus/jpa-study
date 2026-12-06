package com.example.jpalab.tasks.t33;

import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 33, задание 05. Bulk DELETE через @Modifying: строки категории
 * удалены из БД одним DELETE по условию, родитель-категория не тронут
 * (bulk DELETE не знает про FK и каскады — но здесь FK-инвариант не
 * нарушается, так как удаляем «нижний» конец связи). Метод вернул число
 * удалённых строк.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] bulkDeleteRemovesRows(String catName, int n)
 * — tx1: создаёт категорию catName с n товарами; tx2: bulk DELETE
 * всех товаров категории; отчёт [rows] (ожидаемо: [n]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK05Test {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from products where name like 'T33-%'");
        jdbc.execute("delete from categories where name like 'T33-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("bulkOperationsService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'bulkOperationsService'. Создайте @Service "
                    + "com.example.jpalab.service.BulkOperationsService в src/main/java.", e);
        }
    }

    private <T> T capture(java.util.function.Supplier<T> action) {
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
    void bulkDeleteRemovesRows() {
        String catName = "T33-T5";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "bulkDeleteRemovesRows",
                new Class<?>[]{String.class, int.class}, catName, 3));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [rows]").hasSize(1);
        assertThat((Integer) r[0])
                .as("bulk DELETE затронул все три строки — возвращено число удалённых строк")
                .isEqualTo(3);

        assertThat(count(sql, "delete from products"))
                .as("именно ОДИН bulk-DELETE по условию, а не три построчных\n" + sql)
                .isEqualTo(1);
        assertThat(sql)
                .as("bulk-DELETE идёт по условию категории")
                .anySatisfy(q -> assertThat(q.toLowerCase())
                        .contains("delete from products")
                        .contains("category_id"));
        assertThat(count(sql, "delete from categories"))
                .as("категория не удалена")
                .isEqualTo(0);

        Integer productsLeft = jdbc.queryForObject(
                "select count(*) from products where name like ?", Integer.class, catName + "%");
        assertThat(productsLeft).as("товары категории физически удалены из БД").isEqualTo(0);
        Integer categoriesLeft = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, catName);
        assertThat(categoriesLeft).as("категория осталась в БД").isEqualTo(1);
    }
}
