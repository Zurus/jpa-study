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
 * Тема 32, задание 09. rollbackFor: явное объявление «откатываться и на
 * checked-исключения» перевешивает дефолт задания 08. Та же конструкция
 * (persist + flush + checked-исключение), но @Transactional(rollbackFor =
 * Exception.class) — теперь прокси откатывает транзакцию.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   @Transactional(rollbackFor = Exception.class)
 *   void rollbackForChecked(String name) throws Exception
 * — persist + flush категории, затем выбросить checked-исключение.
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK09Test {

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
    void rollbackForRollsBackOnCheckedException() {
        String name = "T32-09 ROLLBACKFOR";

        SqlCapture.start();
        AssertionError fromInvoke = null;
        try {
            TaskTestSupport.invoke(requireService(),
                    "rollbackForChecked", new Class<?>[]{String.class}, name);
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
                .as("INSERT был ВЫПОЛНЕН (flush до исключения) — и только затем откатился\n" + sql)
                .isEqualTo(1);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb)
                .as("rollbackFor: checked-исключение теперь откатывает транзакцию — строки в БД нет")
                .isZero();
    }
}
