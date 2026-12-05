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
 * Тема 32, задание 03. Внешний (через прокси) вызов @Transactional-метода
 * создаёт транзакцию — в контрасте с self-invocation из задания 02.
 * Метод proxyVsSelf вызывает workInTx дважды: self.workInTx(proxyName) —
 * через самовнедрённый прокси (транзакция создаётся, persist succeeds)
 * и this.workInTx(selfName) — напрямую (транзакции нет,
 * TransactionRequiredException).
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   Object[] proxyVsSelf(String proxyName, String selfName)
 * — отчёт [proxyTxActive, proxyExName, selfTxActive, selfExName]
 * (ожидаемо: [true, null, false, "TransactionRequiredException"]).
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK03Test {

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
    void externalCallThroughProxyCreatesTransaction() {
        String proxyName = "T32-03 PROXY";
        String selfName = "T32-03 SELF";

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "proxyVsSelf", new Class<?>[]{String.class, String.class}, proxyName, selfName));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [proxyTxActive, proxyExName, selfTxActive, selfExName]")
                .hasSize(4);
        assertThat(r[0])
                .as("вызов через самовнедрённый прокси: транзакция создаётся\n" + sql)
                .isEqualTo(true);
        assertThat(r[1])
                .as("через прокси persist прошёл успешно — исключения нет").isNull();
        assertThat(r[2])
                .as("вызов через this (self-invocation): транзакции нет").isEqualTo(false);
        assertThat(r[3])
                .as("без транзакции persist бросает TransactionRequiredException")
                .isEqualTo("TransactionRequiredException");

        assertThat(count(sql, "insert into categories"))
                .as("ровно один INSERT — только путь через прокси\n" + sql).isEqualTo(1);
        Integer viaProxy = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, proxyName);
        assertThat(viaProxy).as("строка, сохранённая через прокси, закоммичена").isEqualTo(1);
        Integer viaThis = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, selfName);
        assertThat(viaThis).as("строка, которую пытались сохранить через this, в БД нет").isZero();
    }
}
