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
 * Тема 32, задание 04. @Transactional на PRIVATE-методе: стандартным
 * способом транзакция не создаётся — CGLIB-прокси Spring не может
 * переопределить private-метод, аннотация на него не распространяется,
 * вызов идёт «в лоб». Внутри: isActualTransactionActive() == false,
 * em.persist без транзакции бросает TransactionRequiredException.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   Object[] privateMethodNoTx(String name)
 * — внутри вызывает private @Transactional-метод privateWork(name);
 * отчёт [txActive, persistExName] (ожидаемо:
 * [false, "TransactionRequiredException"]).
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK04Test {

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
    void privateMethodDoesNotCreateTransaction() {
        String name = "T32-04 PRIVATE";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "privateMethodNoTx", new Class<?>[]{String.class}, name));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [txActive, persistExName]").hasSize(2);
        assertThat(r[0])
                .as("private-метод не перехватывается прокси — @Transactional не применяется, " +
                    "транзакции нет\n" + sql)
                .isEqualTo(false);
        assertThat(r[1])
                .as("без активной транзакции em.persist бросает TransactionRequiredException")
                .isEqualTo("TransactionRequiredException");

        assertThat(count(sql, "insert into categories"))
                .as("INSERT не выполнен — транзакции нет\n" + sql).isEqualTo(0);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb).as("в БД ничего не записалось").isZero();
    }
}
