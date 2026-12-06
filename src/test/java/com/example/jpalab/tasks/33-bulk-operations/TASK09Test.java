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
 * Тема 33, задание 09. Bulk UPDATE и повторный доступ к коллекции
 * родителя: рассинхронизация в два варианта:
 *   C1 (коллекция УЖЕ инициализирована): элементы — те же managed-
 *      объекты со СТАРЫМИ ценами; bulk их не трогает; сумма из
 *      коллекции (200) расходится с суммой из БД (500);
 *   C2 (коллекция НЕ инициализирована): доступ после bulk делает
 *      новый SELECT и возвращает свежие данные (250) — ленивая
 *      коллекция «не заметила» bulk, только потому что её ещё не
 *      загружали.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] collectionDesyncAfterBulk(String catName)
 * — одна tx: категория catName+"-C1" с 2 товарами по 100 (коллекцию
 * инициализировать и посчитать сумму); bulk UPDATE C1 на 250; сумма
 * из БД (JPQL); категория catName+"-C2" с 1 товаром по 100 (коллекцию
 * НЕ трогать); bulk UPDATE C2 на 250; первый элемент коллекции C2;
 * отчёт [inMemorySum, dbSum, unloadedFirstPrice]
 * (ожидаемо: [200, 500, 250]).
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK09Test {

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
    void collectionDesyncAfterBulk() {
        String catName = "T33-T9";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "collectionDesyncAfterBulk",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [inMemorySum, dbSum, unloadedFirstPrice]").hasSize(3);

        assertThat((BigDecimal) r[0])
                .as("C1: инициализированная коллекция хранит СТАРЫЕ цены — сумма не пересчитана")
                .isEqualByComparingTo(new BigDecimal("200"));
        assertThat((BigDecimal) r[1])
                .as("C1: в БД bulk уже поставил 250 на товар — сумма другая")
                .isEqualByComparingTo(new BigDecimal("500"));
        assertThat((BigDecimal) r[2])
                .as("C2: неинициализированная коллекция после bulk — данные свежие (новый SELECT)")
                .isEqualByComparingTo(new BigDecimal("250"));

        assertThat(count(sql, "update products"))
                .as("два bulk-UPDATE (C1 и C2)\n" + sql)
                .isEqualTo(2);

        Integer c1AtNew = jdbc.queryForObject(
                "select count(*) from products where name like ? and price = ?",
                Integer.class, catName + "-C1%", new BigDecimal("250"));
        assertThat(c1AtNew).as("C1: обе строки в БД с новой ценой").isEqualTo(2);
        BigDecimal c2Price = jdbc.queryForObject(
                "select price from products where name like ?", BigDecimal.class, catName + "-C2%");
        assertThat(c2Price).as("C2: строка в БД с новой ценой").isEqualByComparingTo(new BigDecimal("250"));
    }
}
