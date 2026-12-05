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
 * Тема 32, задание 02. Self-invocation: публичный метод того же класса
 * вызывает @Transactional-метод через this — вызов НЕ проходит через
 * Spring AOP прокси, аннотация игнорируется, транзакция НЕ создаётся.
 * Внутри: isActualTransactionActive() == false, а em.persist без
 * транзакции бросает TransactionRequiredException.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   Object[] selfInvocationNoTx(String name)
 * — внутри вызывает this.workInTx(name) (workInTx — публичный
 * @Transactional-метод того же класса); отчёт [txActive, persistExName]
 * (ожидаемо: [false, "TransactionRequiredException"]).
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK02Test {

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
    void selfInvocationDoesNotCreateTransaction() {
        String name = "T32-02 SELF";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "selfInvocationNoTx", new Class<?>[]{String.class}, name));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [txActive, persistExName]").hasSize(2);
        assertThat(r[0])
                .as("this.workInTx(...) — без прокси: @Transactional не применяется, транзакции нет\n" + sql)
                .isEqualTo(false);
        assertThat(r[1])
                .as("без активной транзакции em.persist бросает TransactionRequiredException")
                .isEqualTo("TransactionRequiredException");

        assertThat(count(sql, "insert into categories"))
                .as("INSERT не выполнен — транзакции, в которой можно было бы сохранить, нет\n" + sql)
                .isEqualTo(0);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb).as("в БД ничего не записалось").isZero();
    }
}
