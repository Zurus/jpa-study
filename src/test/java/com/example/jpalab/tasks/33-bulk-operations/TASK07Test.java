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
 * Тема 33, задание 07. Bulk DELETE с clearAutomatically = true:
 * «призрак» из задания 06 здесь не остаётся — после bulk DELETE
 * persistence context очищается: em.contains(inst) становится false,
 * повторный em.find возвращает null (строки нет в БД, в PC пусто).
 * Контраст с заданием 06: единственное отличие — атрибут @Modifying.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] clearAutomaticallyAfterDelete(String catName)
 * — одна tx: создаёт категорию с 1 товаром; inst = em.find;
 * bulk DELETE с clearAutomatically по id; отчёт ДО коммита
 * [rows, containsBefore, containsAfter, reFindIsNullOrphaned]
 * (ожидаемо: [1, true, false, true]).
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK07Test {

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
    void clearAutomaticallyAfterDelete() {
        String catName = "T33-T7";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "clearAutomaticallyAfterDelete",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [rows, containsBefore, containsAfter, reFindIsNullOrphaned]")
                .hasSize(4);
        assertThat((Integer) r[0]).as("bulk DELETE удалил одну строку").isEqualTo(1);
        assertThat((Boolean) r[1]).as("до bulk DELETE экземпляр управляем").isTrue();
        assertThat((Boolean) r[2])
                .as("ПОСЛЕ bulk DELETE с clearAutomatically: PC очищен, призрака нет")
                .isFalse();
        assertThat((Boolean) r[3])
                .as("повторный em.find — null: ни в PC, ни в БД сущности больше нет")
                .isTrue();

        assertThat(sql)
                .as("использован bulk-DELETE по id")
                .anySatisfy(q -> assertThat(q.toLowerCase()).contains("delete from products"));

        Integer productsLeft = jdbc.queryForObject(
                "select count(*) from products where name like ?", Integer.class, catName + "%");
        assertThat(productsLeft).as("строка в БД удалена").isEqualTo(0);
    }
}
