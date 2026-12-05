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
 * Тема 31, задание 10 (ловушка). Полный матричный отчёт о том,
 * почему orphanRemoval и cascade = REMOVE путают:
 *  f1 — cascade=REMOVE: ребёнок, ВЫНЯТЫЙ ИЗ КОЛЛЕКЦИИ, живёт в БД (FK цела);
 *  f2 — orphanRemoval: тот же приём УБИВАЕТ ребёнка (DELETE);
 *  f3 — orphanRemoval БЕЗ cascade = REMOVE: em.remove(родитель) всё равно
 *       удаляет детей (орфан-обработка при удалении родителя);
 *  f4 — cascade=REMOVE: em.remove(родитель) тоже удаляет детей
 *       (единственное, что он делает);
 *  f5a — PERSIST в маппинге (вместе с orphanRemoval): transient-ребёнок
 *        сохраняется вместе с em.persist(родитель);
 *        (факт стека: сам по себе orphanRemoval в Hibernate 6 PERSIST не подразумевает);
 *  f5b — cascade=REMOVE НЕ включает PERSIST: тот же transient-ребёнок
 *        НЕ сохраняется (ни строки, ни id).
 * Ожидаемая матрица: [true, true, true, true, true, false].
 *
 * Контракт задания (см. tasks/31-orphan-removal-vs-cascade/README.md):
 * сервис com.example.jpalab.service.OrphanCascadeService, метод
 *   Object[] confusionReport()
 * — сценарий (все имена с префиксом «T31-10 »):
 *  S1: сид — OrphanParent «T31-10 ORPHAN-1» с 1 ребёнком и
 *      CascadeParent «T31-10 CASCADE-1» с 1 ребёнком;
 *  S2: у ORPHAN-1 вынимает ребёнка из коллекции;
 *  S3: у CASCADE-1 вынимает ребёнка из коллекции;
 *  S4: создаёт «T31-10 ORPHAN-2» с 2 детьми и em.remove его;
 *  S5: создаёт «T31-10 CASCADE-2» с 2 детьми и em.remove его;
 *  S6: создаёт «T31-10 ORPHAN-3» с transient-ребёнком в коллекции,
 *      persist только родителя;
 *  S7: создаёт «T31-10 CASCADE-3» с transient-ребёнком в коллекции,
 *      persist только родителя;
 * отчёт [f1..f6] (Boolean).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * SQL — SqlCapture; состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'orphanCascadeService' нет.
 */
@SpringBootTest
class TASK10Test {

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
    void confusionMatrixFacts() {
        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "confusionReport", new Class<?>[]{}));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает матрицу [f1..f6]").hasSize(6);
        assertThat(r[0])
                .as("f1: cascade=REMOVE + вынимание из коллекции — ребёнок ЖИВ (FK цела)")
                .isEqualTo(true);
        assertThat(r[1])
                .as("f2: orphanRemoval + вынимание из коллекции — ребёнок УДАЛЁН")
                .isEqualTo(true);
        assertThat(r[2])
                .as("f3: orphanRemoval БЕЗ cascade = REMOVE — em.remove(родитель) удалил детей и родителя")
                .isEqualTo(true);
        assertThat(r[3])
                .as("f4: cascade=REMOVE — em.remove(родитель) удалил детей и родителя")
                .isEqualTo(true);
        assertThat(r[4])
                .as("f5a: PERSIST в маппинге (вместе с orphanRemoval) — transient-ребёнок сохранён")
                .isEqualTo(true);
        assertThat(r[5])
                .as("f5b: cascade=REMOVE не включает PERSIST — transient-ребёнок НЕ сохранён")
                .isEqualTo(false);

        // SQL-отпечаток фиксированного сценария S1..S7
        assertThat(count(sql, "insert into orphan_parents"))
                .as("S1+S4+S6: ровно 3 родителя-сид\n" + sql).isEqualTo(3);
        assertThat(count(sql, "insert into orphan_children"))
                .as("S1(1) + S4(2) + S6(1, cascade PERSIST) = 4").isEqualTo(4);
        assertThat(count(sql, "insert into cascade_parents"))
                .as("S1+S5+S7: ровно 3 родителя-сид").isEqualTo(3);
        assertThat(count(sql, "insert into cascade_children"))
                .as("S1(1) + S5(2) + S7(0 — transient без PERSIST) = 3").isEqualTo(3);
        assertThat(count(sql, "delete from orphan_children"))
                .as("S2(1) + S4(2) = 3 DELETE сирот").isEqualTo(3);
        assertThat(count(sql, "delete from orphan_parents"))
                .as("S4: один DELETE родителя").isEqualTo(1);
        assertThat(count(sql, "delete from cascade_children"))
                .as("S3(0 — вынимание не удаляет) + S5(2) = 2 DELETE (только каскад remove)").isEqualTo(2);
        assertThat(count(sql, "delete from cascade_parents"))
                .as("S5: один DELETE родителя").isEqualTo(1);

        // итоговое состояние БД
        Integer orphanParents = jdbc.queryForObject(
                "select count(*) from orphan_parents where name like ?", Integer.class, "T31-10 ORPHAN-%");
        assertThat(orphanParents)
                .as("остались живыми ORPHAN-1 (без детей) и ORPHAN-3 (с PERSIST-ребёнком)")
                .isEqualTo(2);
        Integer orphanChildren = jdbc.queryForObject(
                "select count(*) from orphan_children c join orphan_parents p on c.parent_id = p.id "
                        + "where p.name = ?", Integer.class, "T31-10 ORPHAN-3");
        assertThat(orphanChildren)
                .as("единственный выживший orphan-ребёнок — PERSIST-ребёнок ORPHAN-3")
                .isEqualTo(1);
        Integer cascadeParents = jdbc.queryForObject(
                "select count(*) from cascade_parents where name like ?", Integer.class, "T31-10 CASCADE-%");
        assertThat(cascadeParents)
                .as("остались живыми CASCADE-1 (с ребёнком) и CASCADE-3 (БЕЗ ребёнка)")
                .isEqualTo(2);
        Integer cascadeChildren = jdbc.queryForObject(
                "select count(*) from cascade_children c join cascade_parents p on c.parent_id = p.id "
                        + "where p.name = ?", Integer.class, "T31-10 CASCADE-1");
        assertThat(cascadeChildren)
                .as("вынутый из CASCADE-1 ребёнок ЦЕЛ со своим parent_id; у CASCADE-3 строк детей нет")
                .isEqualTo(1);
    }
}
