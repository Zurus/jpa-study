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
 * Тема 31, задание 09. Прямое сравнение при удалении РОДИТЕЛЯ:
 * OrphanParent (PERSIST + MERGE + orphanRemoval = true, без
 * cascade = REMOVE) и CascadeParent (только cascade = REMOVE, без
 * orphanRemoval) —
 * em.remove каждого родителя даёт DELETE всех детей В ОБОИХ
 * случаях: при удалении родителя оба механизма срабатывают, и
 * итог идентичен (все строки детей и родителя исчезают).
 * Различие между конструкциями проявляется только на ИЗМЕНЕНИЯХ
 * коллекции (задания 02/06/08).
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService, метод
 *   Object[] compareParentRemoval(int childrenPerParent)
 * — tx1: создаёт OrphanParent «T31-09 ORPHAN» и CascadeParent
 * «T31-09 CASCADE», у каждого childrenPerParent детей; tx2:
 * em.remove(OrphanParent); tx3: em.remove(CascadeParent); отчёт
 * [orphanParentId, cascadeParentId, orphanChildrenLeftInDb,
 * cascadeChildrenLeftInDb, orphanParentStillInDb,
 * cascadeParentStillInDb] (ожидаемо: [id, id, 0, 0, false, false]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK09Test {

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
    void bothMechanismsDeleteChildrenOnParentRemoval() {
        int n = 2;

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "compareParentRemoval",
                new Class<?>[]{int.class}, n));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт из 6 значений").hasSize(6);
        Long orphanParentId = (Long) r[0];
        Long cascadeParentId = (Long) r[1];
        assertThat(orphanParentId).as("id OrphanParent").isNotNull();
        assertThat(cascadeParentId).as("id CascadeParent").isNotNull();
        assertThat(((Number) r[2]).longValue())
                .as("дети OrphanParent (маппинг БЕЗ cascade = REMOVE!) удалены").isZero();
        assertThat(((Number) r[3]).longValue())
                .as("дети CascadeParent удалены (каскад remove)").isZero();
        assertThat(r[4]).as("OrphanParent удалён").isEqualTo(false);
        assertThat(r[5]).as("CascadeParent удалён").isEqualTo(false);

        assertThat(count(sql, "delete from orphan_children"))
                .as("orphanRemoval = true (в маппинге нет cascade = REMOVE) достаточно, "
                        + "чтобы em.remove(родитель) удалил всех детей\n" + sql)
                .isEqualTo(n);
        assertThat(count(sql, "delete from cascade_children"))
                .as("cascade = REMOVE: em.remove(родитель) удалил всех детей")
                .isEqualTo(n);
        assertThat(count(sql, "delete from orphan_parents")).isEqualTo(1);
        assertThat(count(sql, "delete from cascade_parents")).isEqualTo(1);

        Integer orphanLeft = jdbc.queryForObject(
                "select count(*) from orphan_children where parent_id = ?", Integer.class, orphanParentId);
        assertThat(orphanLeft).as("в БД нет детей удалённого OrphanParent").isZero();
        Integer cascadeLeft = jdbc.queryForObject(
                "select count(*) from cascade_children where parent_id = ?", Integer.class, cascadeParentId);
        assertThat(cascadeLeft).as("в БД нет детей удалённого CascadeParent").isZero();
        Integer orphanParents = jdbc.queryForObject(
                "select count(*) from orphan_parents where id = ?", Integer.class, orphanParentId);
        assertThat(orphanParents).isZero();
        Integer cascadeParents = jdbc.queryForObject(
                "select count(*) from cascade_parents where id = ?", Integer.class, cascadeParentId);
        assertThat(cascadeParents).isZero();
    }
}
