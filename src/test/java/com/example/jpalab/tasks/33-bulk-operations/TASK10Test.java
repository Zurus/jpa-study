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
 * Тема 33, задание 10 (ловушка). Bulk operation и устаревший
 * persistence context: код «считает» данные из уже инициализированной
 * коллекции ДО bulk UPDATE, bulk меняет БД (100 → 555), а код
 * продолжает принимать решение по СТАРОЙ сумме (200): «товары дешёвые,
 * даём скидку» — при том что реальная сумма в БД 1110. Никто не бросает
 * исключение, ничего не логгирует — решение просто принято по
 * устаревшим данным. Классический сценарий тихого рассинхрона.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] stalePcTrap(String catName)
 * — одна tx: категория с 2 товарами по 100; сумма из коллекции (в памяти);
 * bulk UPDATE на 555; сумма из БД (JPQL); решение «скидка» по сумме
 * в памяти (условие: сумма < 300); отчёт
 * [inMemoryTotal, discountEligible, dbTotal]
 * (ожидаемо: [200, true, 1110]).
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK10Test {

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

    @Test
    void stalePcTrap() {
        String catName = "T33-T10";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "stalePcTrap",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [inMemoryTotal, discountEligible, dbTotal]").hasSize(3);

        BigDecimal inMemoryTotal = (BigDecimal) r[0];
        boolean discountEligible = (Boolean) r[1];
        BigDecimal dbTotal = (BigDecimal) r[2];

        assertThat(inMemoryTotal)
                .as("сумма из коллекции посчитана ДО bulk — она устарела")
                .isEqualByComparingTo(new BigDecimal("200"));
        assertThat(dbTotal)
                .as("реальная сумма в БД после bulk")
                .isEqualByComparingTo(new BigDecimal("1110"));
        assertThat(discountEligible)
                .as("решение «даём скидку» принято по СТАРОЙ сумме (200 < 300) — ловушка сработала")
                .isTrue();
        assertThat(inMemoryTotal.compareTo(dbTotal))
                .as("в памяти и в БД — разные миры: 200 против 1110")
                .isLessThan(0);

        assertThat(sql)
                .as("bulk UPDATE отработал")
                .anySatisfy(q -> assertThat(q.toLowerCase())
                        .contains("update products")
                        .contains("category_id"));

        Integer atNewPrice = jdbc.queryForObject(
                "select count(*) from products where name like ? and price = ?",
                Integer.class, catName + "%", new BigDecimal("555"));
        assertThat(atNewPrice)
                .as("в БД оба товара по 555 — решение о скидке принималось не об этих ценах")
                .isEqualTo(2);
    }
}
