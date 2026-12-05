package com.example.jpalab.tasks.t31;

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
 * Тема 31, задание 04. cascade = REMOVE (без orphanRemoval):
 * em.remove(родитель) — операция remove каскадно распространяется
 * на всех детей коллекции, и каждый ребёнок получает свой физический
 * DELETE. Контраст с заданием 02: на ИЗМЕНЕНИЕ коллекции cascade =
 * REMOVE не реагирует, а на REMOVE родителя — реагирует.
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService, метод
 *   Object[] removeCascadeParent(String parentName, int childrenCount)
 * — tx1: создаёт CascadeParent с childrenCount детьми (persist детей
 * явный: cascade = REMOVE не персистит); tx2: em.remove(родитель);
 * отчёт [parentId, childrenBefore, childrenLeftInDb, parentStillInDb]
 * (ожидаемо: [id, n, 0, false]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK04Test {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from orphan_children");
        jdbc.execute("delete from orphan_parents");
        jdbc.execute("delete from cascade_children");
        jdbc.execute("delete from cascade_parents");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("orphanCascadeService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'orphanCascadeService'. Создайте @Service "
                    + "com.example.jpalab.service.OrphanCascadeService в src/main/java.", e);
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
    void cascadeRemoveDeletesChildrenOnParentRemoval() {
        String parentName = "T31-04 CASCADE";
        int n = 2;

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "removeCascadeParent",
                new Class<?>[]{String.class, int.class}, parentName, n));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [parentId, childrenBefore, childrenLeftInDb, parentStillInDb]")
                .hasSize(4);
        Long parentId = (Long) r[0];
        assertThat(parentId).as("id удалённого родителя").isNotNull();
        assertThat(((Number) r[1]).longValue()).as("childrenBefore — входное число детей").isEqualTo(n);
        assertThat(((Number) r[2]).longValue())
                .as("cascade=REMOVE: em.remove(родитель) удаляет всех детей")
                .isZero();
        assertThat(r[3]).as("родитель удалён из БД").isEqualTo(false);

        assertThat(count(sql, "delete from cascade_children"))
                .as("каждый ребёнок — свой DELETE (каскад операции remove)\n" + sql)
                .isEqualTo(n);
        assertThat(count(sql, "delete from cascade_parents"))
                .as("сам родитель — ровно один DELETE").isEqualTo(1);

        Integer parentsLeft = jdbc.queryForObject(
                "select count(*) from cascade_parents where id = ?", Integer.class, parentId);
        assertThat(parentsLeft).as("строка родителя удалена").isZero();
        Integer childrenLeft = jdbc.queryForObject(
                "select count(*) from cascade_children where parent_id = ?", Integer.class, parentId);
        assertThat(childrenLeft).as("строк детей не осталось").isZero();
    }
}
