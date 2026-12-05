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
 * Тема 31, задание 02. cascade = REMOVE (без orphanRemoval): вынимание
 * ребёнка из коллекции родителя НЕ даёт никакого DELETE (и никакого
 * UPDATE): child-строка остаётся в БД, её FK по-прежнему указывает
 * на родителя — связь физически не разорвана. cascade = REMOVE
 * распространяет только операцию REMOVE, а «вынули из коллекции» —
 * не операция remove.
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService, метод
 *   Object[] removeChildFromCascadeCollection(String parentName, String childName)
 * — tx1: создаёт CascadeParent с двумя детьми (childName и
 * childName+"-sibling", persist-я детей явно: cascade = REMOVE не
 * персистит); tx2: вынимает из коллекции ребёнка childName; отчёт
 * [childId, childStillInDb] (ожидаемо: [id, true]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK02Test {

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
    void cascadeRemoveDoesNotDeleteChildRemovedFromCollection() {
        String parentName = "T31-02 CASCADE";
        String childName = "T31-02 CHILD";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "removeChildFromCascadeCollection",
                new Class<?>[]{String.class, String.class}, parentName, childName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [childId, childStillInDb]").hasSize(2);
        Long childId = (Long) r[0];
        assertThat(childId).as("id вынутого ребёнка").isNotNull();
        assertThat(r[1])
                .as("cascade=REMOVE (без orphanRemoval): вынимание из коллекции НЕ удаляет ребёнка")
                .isEqualTo(true);

        assertThat(count(sql, "delete from cascade_children"))
                .as("DELETE ребёнка нет: cascade = REMOVE не реагирует на изменение коллекции\n" + sql)
                .isEqualTo(0);
        assertThat(count(sql, "update cascade_children"))
                .as("FK не обнуляется: UPDATE нет — связь в БД не трогают вовсе")
                .isEqualTo(0);
        assertThat(count(sql, "delete from cascade_parents"))
                .as("родитель жив").isEqualTo(0);

        Long parentId = jdbc.queryForObject(
                "select id from cascade_parents where name = ?", Long.class, parentName);
        assertThat(parentId).as("родитель остался в БД").isNotNull();
        Long fk = jdbc.queryForObject(
                "select parent_id from cascade_children where id = ?", Long.class, childId);
        assertThat(fk)
                .as("FK вынутого ребёнка по-прежнему указывает на родителя — связь физически цела")
                .isEqualTo(parentId);
        Integer total = jdbc.queryForObject(
                "select count(*) from cascade_children where parent_id = ?", Integer.class, parentId);
        assertThat(total)
                .as("обе строки детей физически в БД (вынутый и соседний)")
                .isEqualTo(2);
    }
}
