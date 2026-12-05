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
 * Тема 32, задание 06. Propagation.REQUIRES_NEW: метод всегда работает в
 * СОБСТВЕННОЙ физической транзакции — существующая приостанавливается.
 * Доказательство: тест открывает внешнюю транзакцию (TransactionTemplate),
 * внутри вызывает requiresNewOwn (своя tx, commit по возврату метода),
 * затем откатывает внешнюю — и строка, сохранённая «внутри», ПЕРЕЖИВАЕТ
 * внешний rollback, потому что была закоммичена отдельно.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   @Transactional(propagation = Propagation.REQUIRES_NEW)
 *   Boolean requiresNewOwn(String name)
 * — persist + flush категории, возвращает isActualTransactionActive()
 * (ожидаемо: true).
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK06Test {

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
    void requiresNewCreatesNewTransaction() {
        String name = "T32-06 NEW";

        SqlCapture.start();
        AtomicReference<Boolean> txActive = new AtomicReference<>();
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                txActive.set(TaskTestSupport.invoke(requireService(),
                        "requiresNewOwn", new Class<?>[]{String.class}, name));
                status.setRollbackOnly(); // внешний rollback: «своя» tx уже закоммичена
            });
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(txActive.get())
                .as("REQUIRES_NEW внутри открытой транзакции: активная транзакция есть " +
                    "(своя новая — внешняя приостановлена)\n" + sql)
                .isEqualTo(true);
        assertThat(count(sql, "insert into categories"))
                .as("persist выполнен ровно один раз\n" + sql).isEqualTo(1);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb)
                .as("внешняя транзакция откатилась, а «внутренняя» строка ЦЕЛА: " +
                    "REQUIRES_NEW закоммитил её в собственной физической транзакции")
                .isEqualTo(1);
    }
}
