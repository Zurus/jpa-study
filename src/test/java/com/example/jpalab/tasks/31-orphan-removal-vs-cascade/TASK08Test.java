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
 * Тема 31, задание 08. cascade = REMOVE (без orphanRemoval):
 * clear() коллекции — никакого DML: ни DELETE, ни UPDATE (FK не
 * обнуляется). Все N строк детей остаются в БД со старым
 * parent_id: «пустая» коллекция существует только в памяти,
 * физически дети всё ещё привязаны к родителю.
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService, метод
 *   Object[] clearCascadeCollection(String parentName, int childrenCount)
 * — tx1: создаёт CascadeParent с childrenCount детьми (persist детей
 * явный); tx2: getChildren().clear(); отчёт [parentId,
 * childrenBefore, childrenLeftInDb, parentStillInDb] (ожидаемо:
 * [id, n, n, true]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK08Test {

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
    void cascadeRemoveKeepsAllChildrenOnClear() {
        String parentName = "T31-08 CASCADE";
        int n = 3;

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "clearCascadeCollection",
                new Class<?>[]{String.class, int.class}, parentName, n));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [parentId, childrenBefore, childrenLeftInDb, parentStillInDb]")
                .hasSize(4);
        Long parentId = (Long) r[0];
        assertThat(parentId).as("id родителя").isNotNull();
        assertThat(((Number) r[1]).longValue()).as("childrenBefore — входное число детей").isEqualTo(n);
        assertThat(((Number) r[2]).longValue())
                .as("cascade=REMOVE: clear() НЕ тронул детей — все N строк в БД")
                .isEqualTo(n);
        assertThat(r[3]).as("родитель жив").isEqualTo(true);

        assertThat(count(sql, "delete from cascade_children"))
                .as("DELETE детей нет: orphan-обработки нет\n" + sql).isEqualTo(0);
        assertThat(count(sql, "update cascade_children"))
                .as("FK не обнуляется: UPDATE нет — BД вообще не тронули в tx2").isEqualTo(0);
        assertThat(count(sql, "delete from cascade_parents"))
                .as("родитель жив").isEqualTo(0);

        Integer childrenLeft = jdbc.queryForObject(
                "select count(*) from cascade_children where parent_id = ?", Integer.class, parentId);
        assertThat(childrenLeft)
                .as("все N детей физически в БД со старым parent_id")
                .isEqualTo(n);
        Long fkOfFirst = jdbc.queryForObject(
                "select parent_id from cascade_children where parent_id = ? limit 1",
                Long.class, parentId);
        assertThat(fkOfFirst).as("FK детей по-прежнему указывает на родителя").isEqualTo(parentId);
    }
}
