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
 * Тема 32, задание 08. Checked-исключение внутри @Transactional-метода
 * (стандартная аннотация без атрибутов): по умолчанию откатываются ТОЛЬКО
 * RuntimeException и Error, checked-исключение транзакцию НЕ откатывает —
 * прокси пропускает его наружу, а транзакция закоммичивается.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   @Transactional void checkedDefault(String name) throws Exception
 * — persist + flush категории, затем выбросить checked-исключение
 * (например, new Exception(...)).
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK08Test {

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
    void checkedExceptionCommitsByDefault() {
        String name = "T32-08 CHECKED";

        SqlCapture.start();
        AssertionError fromInvoke = null;
        try {
            TaskTestSupport.invoke(requireService(),
                    "checkedDefault", new Class<?>[]{String.class}, name);
        } catch (AssertionError e) {
            fromInvoke = e; // рефлексия оборачивает checked-исключение в AssertionError
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(fromInvoke)
                .as("метод выбросил исключение (рефлексия обёрнула checked в AssertionError)")
                .isNotNull();
        assertThat(fromInvoke.getCause())
                .as("реальное исключение — checked (не RuntimeException, не Error)")
                .isInstanceOf(Exception.class)
                .isNotInstanceOf(RuntimeException.class);

        assertThat(count(sql, "insert into categories"))
                .as("INSERT был выполнен\n" + sql).isEqualTo(1);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb)
                .as("checked-исключение: по умолчанию rollback НЕ происходит — " +
                    "транзакция закоммичена, строка в БД есть")
                .isEqualTo(1);
    }
}
