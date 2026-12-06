package com.example.jpalab.tasks.t33;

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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 33, задание 01. Вход в тему: bulk UPDATE через @Modifying в
 * репозитории, который студент создаёт сам (BulkPcProbeRepository) и
 * вызывает через сервис. Проверяется сам факт изменения в БД: все строки
 * категории получили новую цену ОДНИМ bulk-выполнением (1 UPDATE по
 * условию, а не N построчных UPDATE), метод вернул число затронутых
 * строк. Состояние persistence context здесь не проверяется — это
 * предмет следующих заданий темы.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] bulkUpdateChangesDb(String catName, int n)
 * — tx1: создаёт категорию catName с n товарами по цене 100; tx2:
 * bulk UPDATE цены всех товаров категории на 250; отчёт [rows]
 * (ожидаемо: [n]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK01Test {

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
                    + "com.example.jpalab.service.BulkOperationsService в src/main/java "
                    + "(и репозиторий с @Modifying-методами, см. README темы 33).", e);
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
    void bulkUpdateChangesDb() {
        String catName = "T33-T1";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "bulkUpdateChangesDb",
                new Class<?>[]{String.class, int.class}, catName, 2));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [rows]").hasSize(1);
        assertThat((Integer) r[0])
                .as("bulk UPDATE затронул обе строки — возвращено число обновлённых строк")
                .isEqualTo(2);

        assertThat(count(sql, "update products"))
                .as("именно ОДИН bulk-UPDATE по условию, а не два построчных\n" + sql)
                .isEqualTo(1);
        assertThat(sql)
                .as("bulk-UPDATE идёт по условию категории")
                .anySatisfy(q -> assertThat(q.toLowerCase())
                        .contains("update products")
                        .contains("category_id"));

        Integer atNewPrice = jdbc.queryForObject(
                "select count(*) from products where name like ? and price = ?",
                Integer.class, catName + "%", new BigDecimal("250"));
        assertThat(atNewPrice).as("обе строки категории в БД с новой ценой").isEqualTo(2);
        Integer atOldPrice = jdbc.queryForObject(
                "select count(*) from products where name like ? and price = ?",
                Integer.class, catName + "%", new BigDecimal("100"));
        assertThat(atOldPrice).as("старой цены в БД больше нет").isEqualTo(0);
    }
}
