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
 * Тема 32, задание 07. RuntimeException внутри @Transactional-метода:
 * прокси перехватывает unchecked-исключение, помечает транзакцию на
 * rollback, и DML, уже отправленный в БД (INSERT при flush), откатывается.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   @Transactional void runtimeRollback(String name)
 * — persist + flush категории, затем выбросить RuntimeException.
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK07Test {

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
    void runtimeExceptionRollsBackTransaction() {
        String name = "T32-07 RUNTIME";

        SqlCapture.start();
        try {
            TaskTestSupport.invoke(requireService(),
                    "runtimeRollback", new Class<?>[]{String.class}, name);
            throw new AssertionError("метод обязан выбросить RuntimeException");
        } catch (RuntimeException e) {
            assertThat(e).as("прокси транслирует RuntimeException наружу")
                    .isInstanceOf(RuntimeException.class);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(count(sql, "insert into categories"))
                .as("INSERT был ВЫПОЛНЕН (flush до исключения) — и только затем откатился\n" + sql)
                .isEqualTo(1);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb)
                .as("unchecked-исключение: транзакция откатилась — строки в БД нет")
                .isZero();
    }
}
