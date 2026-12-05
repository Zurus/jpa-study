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
 * Тема 31, задание 01. orphanRemoval = true: вынимание «взрослого»
 * ребёнка из коллекции родителя (без em.remove на нём) при flush даёт
 * физический DELETE строки ребёнка — Hibernate считает его сиротой.
 * Родитель при этом остаётся жив, соседние дети не затрагиваются,
 * FK ни у кого не обнуляется (нет UPDATE).
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService (бин
 * 'orphanCascadeService'), метод
 *   Object[] removeChildFromOrphanCollection(String parentName, String childName)
 * — tx1: создаёт OrphanParent с двумя детьми (childName и childName+"-sibling");
 * tx2: вынимает из коллекции ребёнка childName; отчёт [childId,
 * childStillInDb] (ожидаемо: [id, false]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK01Test {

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
    void orphanRemovalDeletesChildRemovedFromCollection() {
        String parentName = "T31-01 ORPHAN";
        String childName = "T31-01 CHILD";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "removeChildFromOrphanCollection",
                new Class<?>[]{String.class, String.class}, parentName, childName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [childId, childStillInDb]").hasSize(2);
        Long childId = (Long) r[0];
        assertThat(childId).as("id вынутого ребёнка").isNotNull();
        assertThat(r[1])
                .as("orphanRemoval=true: ребёнок, вынутый из коллекции, удалён из БД\n" + sql)
                .isEqualTo(false);

        assertThat(count(sql, "delete from orphan_children"))
                .as("orphanRemoval=true: вынимание из коллекции даёт ровно один DELETE ребёнка\n" + sql)
                .isEqualTo(1);
        assertThat(count(sql, "delete from orphan_parents"))
                .as("родитель жив — его DELETE нет").isEqualTo(0);
        assertThat(count(sql, "update orphan_children"))
                .as("orphan-удаление — физический DELETE, а не обнуление FK (UPDATE)")
                .isEqualTo(0);

        Integer left = jdbc.queryForObject(
                "select count(*) from orphan_children where id = ?", Integer.class, childId);
        assertThat(left).as("строка ребёнка физически удалена из БД").isZero();
        Long parentId = jdbc.queryForObject(
                "select id from orphan_parents where name = ?", Long.class, parentName);
        assertThat(parentId).as("родитель остался в БД").isNotNull();
        Integer siblings = jdbc.queryForObject(
                "select count(*) from orphan_children where parent_id = ?", Integer.class, parentId);
        assertThat(siblings)
                .as("соседний ребёнок не затронут — у родителя остался ровно один")
                .isEqualTo(1);
    }
}
