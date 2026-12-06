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
 * Тема 33, задание 06. Bulk DELETE и managed entity: экземпляр,
 * загруженный до bulk DELETE, ОСТАЁТСЯ в persistence context —
 * «призрак»: em.contains() == true, поля заполнены, id на месте,
 * а строки в БД больше нет. Persistence context не знает о
 * bulk-операции: он обновляется только через JPA-операции
 * (find/refresh/clear) и не отслеживает прямой SQL.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] ghostManagedAfterBulkDelete(String catName)
 * — одна tx: создаёт категорию с 1 товаром; ghost = em.find;
 * bulk DELETE товара по id; отчёт ДО коммита
 * [rows, wasManaged, hasFields, productId] (ожидаемо: [1, true, true, id]).
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK06Test {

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
    void ghostManagedAfterBulkDelete() {
        String catName = "T33-T6";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "ghostManagedAfterBulkDelete",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [rows, wasManaged, hasFields, productId]").hasSize(4);
        assertThat((Integer) r[0]).as("bulk DELETE удалил одну строку").isEqualTo(1);
        assertThat((Boolean) r[1])
                .as("«призрак» по-прежнему в persistence context: em.contains(ghost) == true")
                .isTrue();
        assertThat((Boolean) r[2])
                .as("у призрака всё как у живой сущности: name и price в памяти на месте")
                .isTrue();
        assertThat((Long) r[3]).as("id призрака").isNotNull();

        assertThat(sql)
                .as("использован bulk-DELETE по id")
                .anySatisfy(q -> assertThat(q.toLowerCase()).contains("delete from products"));

        Integer productsLeft = jdbc.queryForObject(
                "select count(*) from products where name like ?", Integer.class, catName + "%");
        assertThat(productsLeft)
                .as("строка в БД реально удалена — в памяти и в БД теперь разные миры")
                .isEqualTo(0);
        Integer categoriesLeft = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, catName);
        assertThat(categoriesLeft).as("категория не тронута").isEqualTo(1);
    }
}
