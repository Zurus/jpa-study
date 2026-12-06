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
 * Тема 33, задание 02. Ядро темы: bulk UPDATE меняет БД напрямую, МИНУЯ
 * persistence context. Managed-экземпляр, загруженный до bulk-запроса,
 * НЕ обновляется: в памяти у него старая цена, em.contains() по-прежнему
 * true (он по-прежнему управляем), а в БД — новая. И при коммите
 * Hibernate НЕ шлёт построчный UPDATE: устаревший экземпляр не «грязный»
 * (in-memory == snapshot), поэтому bulk-значение переживает коммит.
 *
 * Контракт задания (см. tasks/33-bulk-operations/README.md):
 * сервис com.example.jpalab.service.BulkOperationsService, метод
 *   Object[] staleManagedAfterBulkUpdate(String catName)
 * — одна tx: создаёт категорию с 1 товаром по цене 100; em.find
 * (managed); bulk UPDATE цены на 250; отчёт ДО коммита
 * [stalePrice, wasManaged, productId] (ожидаемо: [100, true, id]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'bulkOperationsService' нет.
 */
@SpringBootTest
class TASK02Test {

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
    void staleManagedAfterBulkUpdate() {
        String catName = "T33-T2";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "staleManagedAfterBulkUpdate",
                new Class<?>[]{String.class}, catName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [stalePrice, wasManaged, productId]").hasSize(3);

        assertThat((BigDecimal) r[0])
                .as("managed-экземпляр в persistence context НЕ обновлён: в памяти старая цена")
                .isEqualByComparingTo(new BigDecimal("100"));
        assertThat((Boolean) r[1])
                .as("экземпляр по-прежнему управляем (em.contains == true) — PC ничего не знает о bulk UPDATE")
                .isTrue();
        assertThat((Long) r[2]).as("id товара").isNotNull();

        assertThat(count(sql, "update products"))
                .as("именно bulk-UPDATE, и больше никаких UPDATE")
                .isEqualTo(1);

        BigDecimal priceInDb = jdbc.queryForObject(
                "select price from products where name like ?", BigDecimal.class, catName + "%");
        assertThat(priceInDb)
                .as("а в БД уже новая цена: bulk прошёл мимо persistence context")
                .isEqualByComparingTo(new BigDecimal("250"));
    }
}
