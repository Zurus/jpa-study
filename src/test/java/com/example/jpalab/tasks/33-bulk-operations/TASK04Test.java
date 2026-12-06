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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 33, задание 04. flushAutomatically = true: pending-изменения
 * persistence context выгружаются в БД ПЕРЕД выполнением bulk-запроса.
 * Сценарий: managed-товар «загрязнён» (в памяти цена 150, в БД ещё 100,
 * flush руками не вызывался) → bulk UPDATE с flushAutomatically ставит
 * 250. Проверка: в SQL-логе построчный UPDATE (150) стоит ДО bulk-UPDATE
 * (250) — pending-изменение было выполнено перед bulk; итог в БД —
 * значение BULK (250), bulk переписал выгруженное dirty-изменение;
 * в памяти у экземпляра по-прежнему 150 — он ничего не знает ни о
 * flush, ни о bulk.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] flushAutomaticallyMakesBulkWin(String catName)
 * — одна tx: категория с 1 товаром по цене 100; em.find; managed-
 * изменение цены на 150 (без ручного flush); bulk UPDATE с
 * flushAutomatically = true на 250; отчёт [inMemoryPrice]
 * (ожидаемо: [150]).
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK04Test {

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
    void flushAutomaticallyMakesBulkWin() {
        String catName = "T33-T4";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "flushAutomaticallyMakesBulkWin",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [inMemoryPrice]").hasSize(1);
        assertThat((BigDecimal) r[0])
                .as("в памяти у экземпляра 150: ни о flush, ни о bulk он ничего не знает")
                .isEqualByComparingTo(new BigDecimal("150"));

        // Построчный UPDATE у Product всегда содержит guard по version;
        // bulk UPDATE — только по category_id. Разделяем именно так.
        List<Integer> rowUpdates = new ArrayList<>();
        List<Integer> bulkUpdates = new ArrayList<>();
        for (int i = 0; i < sql.size(); i++) {
            String s = sql.get(i).toLowerCase();
            if (s.contains("update products") && s.contains("version")) {
                rowUpdates.add(i);
            } else if (s.contains("update products") && s.contains("category_id")) {
                bulkUpdates.add(i);
            }
        }
        assertThat(rowUpdates).as("один построчный UPDATE — выгрузка dirty-изменения (150)\n" + sql)
                .hasSize(1);
        assertThat(bulkUpdates).as("один bulk-UPDATE (250)\n" + sql)
                .hasSize(1);
        assertThat(rowUpdates.get(0))
                .as("flushAutomatically: pending-изменение выгружено ПЕРЕД bulk-запросом\n" + sql)
                .isLessThan(bulkUpdates.get(0));

        BigDecimal priceInDb = jdbc.queryForObject(
                "select price from products where name = ?", BigDecimal.class, catName + "-P1");
        assertThat(priceInDb)
                .as("в БД значение BULK (250): bulk отработал после flush и переписал dirty-изменение")
                .isEqualByComparingTo(new BigDecimal("250"));
    }
}
