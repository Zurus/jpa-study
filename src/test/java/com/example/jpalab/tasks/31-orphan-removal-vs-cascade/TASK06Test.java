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
 * Тема 31, задание 06. cascade = REMOVE (без orphanRemoval): замена
 * ребёнка в коллекции — двойной эффект-ловушка. (а) Старый ребёнок
 * НЕ удаляется: ни DELETE, ни UPDATE (FK цела). (б) Новый
 * transient-ребёнок НЕ сохраняется: cascade = REMOVE не включает
 * PERSIST, и inverse-коллекция сама по себе ничего не персистит —
 * в БД его строки нет, id у объекта остаётся null. В памяти
 * «замена» прошла, в БД — ничего.
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService, метод
 *   Object[] replaceChildInCascadeCollection(String parentName,
 *       String oldChildName, String newChildName)
 * — tx1: создаёт CascadeParent с единственным ребёнком oldChildName
 * (persist явный); tx2: вынимает старый, добавляет новый
 * (transient, newChildName); отчёт [oldId, newId, oldStillInDb,
 * newChildInDb] (ожидаемо: [oldId, null, true, false]).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK06Test {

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
    void cascadeRemoveKeepsOldChildAndSkipsNewOne() {
        String parentName = "T31-06 CASCADE";
        String oldName = "T31-06 OLD";
        String newName = "T31-06 NEW";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "replaceChildInCascadeCollection",
                new Class<?>[]{String.class, String.class, String.class},
                parentName, oldName, newName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [oldId, newId, oldStillInDb, newChildInDb]").hasSize(4);
        Long oldId = (Long) r[0];
        assertThat(oldId).as("id старого ребёнка").isNotNull();
        assertThat(r[1]).as("новый ребёнок не сохранён — id не присвоен").isNull();
        assertThat(r[2]).as("старый ребёнок ЦЕЛ в БД").isEqualTo(true);
        assertThat(r[3]).as("новой строки в БД нет").isEqualTo(false);

        assertThat(count(sql, "delete from cascade_children"))
                .as("старый ребёнок не удалён\n" + sql).isEqualTo(0);
        assertThat(count(sql, "insert into cascade_children"))
                .as("только INSERT сида в tx1: новый transient-ребёнок не персистится (нет cascade PERSIST)")
                .isEqualTo(1);
        assertThat(count(sql, "update cascade_children"))
                .as("FK не обнуляется: UPDATE нет").isEqualTo(0);

        Long parentId = jdbc.queryForObject(
                "select id from cascade_parents where name = ?", Long.class, parentName);
        assertThat(parentId).as("родитель остался в БД").isNotNull();
        Long fk = jdbc.queryForObject(
                "select parent_id from cascade_children where id = ?", Long.class, oldId);
        assertThat(fk)
                .as("старый ребёнок по-прежнему привязан к родителю")
                .isEqualTo(parentId);
        Integer newRows = jdbc.queryForObject(
                "select count(*) from cascade_children c join cascade_parents p on c.parent_id = p.id "
                        + "where p.name = ? and c.name = ?",
                Integer.class, parentName, newName);
        assertThat(newRows).as("новой строки в БД нет").isZero();
    }
}
