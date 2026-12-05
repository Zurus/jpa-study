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
 * Тема 31, задание 05. orphanRemoval = true: замена ребёнка в
 * коллекции (вынуть старый + добавить новый в одной транзакции,
 * родитель остаётся) — старый ребёнок получает DELETE (orphan),
 * новый — INSERT и FK на родителя. Ровно один DELETE и ровно
 * один «новый» INSERT.
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService, метод
 *   Object[] replaceChildInOrphanCollection(String parentName,
 *       String oldChildName, String newChildName)
 * — tx1: создаёт OrphanParent с единственным ребёнком oldChildName;
 * tx2: вынимает старый ребёнок из коллекции, добавляет нового
 * (newChildName); отчёт [oldId, newId, oldStillInDb,
 * parentHasExactlyOneChild] (ожидаемо: [oldId, newId, false, true]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK05Test {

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
    void orphanRemovalDeletesReplacedChild() {
        String parentName = "T31-05 ORPHAN";
        String oldName = "T31-05 OLD";
        String newName = "T31-05 NEW";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "replaceChildInOrphanCollection",
                new Class<?>[]{String.class, String.class, String.class},
                parentName, oldName, newName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [oldId, newId, oldStillInDb, parentHasExactlyOneChild]")
                .hasSize(4);
        Long oldId = (Long) r[0];
        Long newId = (Long) r[1];
        assertThat(oldId).as("id старого ребёнка").isNotNull();
        assertThat(newId).as("новый ребёнок сохранён (id присвоен)").isNotNull();
        assertThat(r[2]).as("старый ребёнок удалён из БД").isEqualTo(false);
        assertThat(r[3]).as("у родителя теперь ровно один ребёнок (новый)").isEqualTo(true);

        assertThat(count(sql, "delete from orphan_children"))
                .as("замена при orphanRemoval=true: ровно один DELETE — старый ребёнок\n" + sql)
                .isEqualTo(1);
        assertThat(count(sql, "insert into orphan_children"))
                .as("1 INSERT (сид в tx1) + 1 INSERT (новый ребёнок в tx2)").isEqualTo(2);
        assertThat(count(sql, "delete from orphan_parents"))
                .as("родитель жив").isEqualTo(0);

        Long parentId = jdbc.queryForObject(
                "select id from orphan_parents where name = ?", Long.class, parentName);
        assertThat(parentId).isNotNull();
        Integer oldLeft = jdbc.queryForObject(
                "select count(*) from orphan_children where id = ?", Integer.class, oldId);
        assertThat(oldLeft).as("строка старого ребёнка удалена").isZero();
        Long newFk = jdbc.queryForObject(
                "select parent_id from orphan_children where id = ?", Long.class, newId);
        assertThat(newFk).as("новый ребёнок связан с родителем").isEqualTo(parentId);
        Integer total = jdbc.queryForObject(
                "select count(*) from orphan_children where parent_id = ?", Integer.class, parentId);
        assertThat(total).as("у родителя ровно один ребёнок").isEqualTo(1);
    }
}
