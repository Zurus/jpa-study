package com.example.jpalab.tasks.t32;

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
 * Тема 32, задание 10. ЛОВУШКА: self-invocation и потеря транзакции.
 * Внешний @Transactional-метод вызывает «изолированный» REQUIRES_NEW-метод
 * через this — аннотация не применяется (прокси обойдён), отдельной
 * транзакции нет: внутренняя работа оказывается ВНУТРИ внешней. Затем
 * внешняя транзакция сриывается — и «изолированная» строка, которая
 * должна была пережить rollback, откатывается вместе с внешней.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   @Transactional void lostIsolation(String outerName, String innerName)
 * — persist + flush outerName; вызов this.innerRequiresNew(innerName)
 * (innerRequiresNew — @Transactional(propagation = REQUIRES_NEW) public);
 * затем выбросить RuntimeException.
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK10Test {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from categories where name like 'T32-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("selfInvocationService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'selfInvocationService'. Создайте @Service "
                    + "com.example.jpalab.service.SelfInvocationService в src/main/java.", e);
        }
    }

    private long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    void selfInvocationLosesRequiresNewTransaction() {
        String outerName = "T32-10 OUTER";
        String innerName = "T32-10 INNER";

        SqlCapture.start();
        try {
            TaskTestSupport.invoke(requireService(),
                    "lostIsolation", new Class<?>[]{String.class, String.class},
                    outerName, innerName);
            throw new AssertionError("метод обязан выбросить RuntimeException");
        } catch (RuntimeException e) {
            assertThat(e).as("сбой внешней части транслируется наружу")
                    .isInstanceOf(RuntimeException.class);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(count(sql, "insert into categories"))
                .as("оба INSERT были выполнены: внешний и «внутренний» (flush'нутые до сбоя)\n" + sql)
                .isEqualTo(2);
        Integer outerInDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, outerName);
        assertThat(outerInDb)
                .as("внешняя транзакция откатилась — её строки нет").isZero();
        Integer innerInDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, innerName);
        assertThat(innerInDb)
                .as("ЛОВУШКА: this.innerRequiresNew(...) — REQUIRES_NEW обойдён self-invocation, " +
                    "отдельной транзакции не было, «изолированная» строка откатилась вместе " +
                    "с внешней (здесь она исчезла, а не пережила rollback)")
                .isZero();
    }
}
