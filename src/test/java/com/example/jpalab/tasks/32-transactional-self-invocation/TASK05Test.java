package com.example.jpalab.tasks.t32;

import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 32, задание 05. Propagation.REQUIRED: если транзакция уже открыта —
 * метод присоединяется к НЕЙ (не создаёт свою). Доказательство: тест
 * открывает внешнюю транзакцию (TransactionTemplate), внутри вызывает
 * requiredJoins (persist + flush), затем откатывает внешнюю — и строка,
 * сохранённая «внутри», умирает вместе с ней. Если бы метод открыл свою
 * транзакцию, её commit пережил бы внешний rollback.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   @Transactional(propagation = Propagation.REQUIRED)
 *   Boolean requiredJoins(String name)
 * — persist + flush категории, возвращает isActualTransactionActive()
 * (ожидаемо: true).
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK05Test {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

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
    void requiredJoinsExistingTransaction() {
        String name = "T32-05 REQUIRED";

        SqlCapture.start();
        AtomicReference<Boolean> txActive = new AtomicReference<>();
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                txActive.set(TaskTestSupport.invoke(requireService(),
                        "requiredJoins", new Class<?>[]{String.class}, name));
                status.setRollbackOnly(); // внешний rollback: REQUIRED должен умереть вместе с ним
            });
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(txActive.get())
                .as("REQUIRED внутри открытой транзакции: активная транзакция есть " +
                    "(присоединился к внешней, а не создал свою)\n" + sql)
                .isEqualTo(true);
        assertThat(count(sql, "insert into categories"))
                .as("persist выполнен ровно один раз\n" + sql).isEqualTo(1);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb)
                .as("внешняя транзакция откатилась — и «внутренняя» строка умерла с ней: " +
                    "метод не закоммитил ничего сам, он работал ВНУТРИ чужой транзакции")
                .isZero();
    }
}
