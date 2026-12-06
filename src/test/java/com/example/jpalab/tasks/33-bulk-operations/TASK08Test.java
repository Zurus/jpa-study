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
 * Тема 33, задание 08. Bulk UPDATE и повторный em.find: какие данные
 * вернутся? Два сценария в одной транзакции:
 *   A: bulk БЕЗ clearAutomatically — повторный find возвращает ТООТ ЖЕ
 *      экземпляр (identity по id), у которого СТАРАЯ цена: данные из
 *      БД не перечитываются, кэш первого уровня «закрыт» от bulk;
 *   B: bulk С clearAutomatically — PC очищен, повторный find делает
 *      новый SELECT и возвращает НОВЫЙ экземпляр с актуальной ценой.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] reFindAfterBulkUpdate(String catName)
 * — одна tx: категория с 2 товарами (P1, P2) по цене 100;
 * A: find(P1) → bulk (250, без clear) → find(P1) снова;
 * B: find(P2) → bulk (350, clearAutomatically) → find(P2) снова;
 * отчёт [aSameInstance, aPrice, bSameInstance, bPrice]
 * (ожидаемо: [true, 100, false, 350]).
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK08Test {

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
    void reFindAfterBulkUpdate() {
        String catName = "T33-T8";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "reFindAfterBulkUpdate",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [aSameInstance, aPrice, bSameInstance, bPrice]")
                .hasSize(4);

        assertThat((Boolean) r[0])
                .as("A (без clear): повторный find — ТОТ ЖЕ экземпляр из кэша первого уровня")
                .isTrue();
        assertThat((BigDecimal) r[1])
                .as("A: у возвращённого экземпляра СТАРАЯ цена — данные не перечитаны")
                .isEqualByComparingTo(new BigDecimal("100"));
        assertThat((Boolean) r[2])
                .as("B (clearAutomatically): повторный find — НОВЫЙ экземпляр")
                .isFalse();
        assertThat((BigDecimal) r[3])
                .as("B: новый экземпляр загружен из БД — цена актуальна")
                .isEqualByComparingTo(new BigDecimal("350"));

        BigDecimal priceP1 = jdbc.queryForObject(
                "select price from products where name = ?", BigDecimal.class, catName + "-P1");
        BigDecimal priceP2 = jdbc.queryForObject(
                "select price from products where name = ?", BigDecimal.class, catName + "-P2");
        // В БД к финалу лежат значения второго (cleared) bulk — 350 у обоих.
        assertThat(priceP1).isEqualByComparingTo(new BigDecimal("350"));
        assertThat(priceP2).isEqualByComparingTo(new BigDecimal("350"));
    }
}
