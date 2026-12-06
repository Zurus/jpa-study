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
 * Тема 33, задание 03. clearAutomatically = true: сразу ПОСЛЕ bulk
 * UPDATE persistence context очищается (em.clear()). Устаревший
 * managed-экземпляр из задания 02 здесь становится detached:
 * em.contains(inst1) == false, повторный em.find возвращает НОВЫЙ
 * экземпляр (другая идентичность) уже с актуальной ценой из БД.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] clearAutomaticallyDetaches(String catName)
 * — одна tx: создаёт категорию с 1 товаром по цене 100; inst1 = em.find;
 * bulk UPDATE (clearAutomatically = true) цены на 250; inst2 = em.find;
 * отчёт [inst1Price, inst2Price, sameInstance, containsInst1After]
 * (ожидаемо: [100, 250, false, false]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK03Test {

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
    void clearAutomaticallyDetaches() {
        String catName = "T33-T3";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "clearAutomaticallyDetaches",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [inst1Price, inst2Price, sameInstance, containsInst1After]")
                .hasSize(4);

        assertThat((BigDecimal) r[0])
                .as("первый экземпляр «зафиксировал» старую цену (до очистки PC)")
                .isEqualByComparingTo(new BigDecimal("100"));
        assertThat((BigDecimal) r[1])
                .as("повторный find после clearAutomatically — данные уже актуальны")
                .isEqualByComparingTo(new BigDecimal("250"));
        assertThat((Boolean) r[2])
                .as("inst2 — НОВЫЙ экземпляр: идентичность не та же (PC был очищен)")
                .isFalse();
        assertThat((Boolean) r[3])
                .as("старый экземпляр больше не управляем: em.contains(inst1) == false")
                .isFalse();

        assertThat(sql)
                .as("bulk-UPDATE отработал")
                .anySatisfy(q -> assertThat(q.toLowerCase())
                        .contains("update products")
                        .contains("category_id"));

        BigDecimal priceInDb = jdbc.queryForObject(
                "select price from products where name like ?", BigDecimal.class, catName + "%");
        assertThat(priceInDb).isEqualByComparingTo(new BigDecimal("250"));
    }
}
