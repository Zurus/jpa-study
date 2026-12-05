package com.example.jpalab.tasks.t32;

import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 32, задание 01. @Transactional на public-методе, вызванном СНАРУЖИ
 * (тест → прокси бина): транзакция создаётся. Внутри метода
 * TransactionSynchronizationManager.isActualTransactionActive() == true,
 * persist работает, после возврата вызова транзакция закрыта (commit) и
 * строка есть в БД.
 *
 * Контракт задания (см. tasks/32-transactional-self-invocation/README.md):
 * сервис com.example.jpalab.service.SelfInvocationService (бин
 * 'selfInvocationService'), метод
 *   @Transactional Object[] beginAndCommit(String name)
 * — отчёт [txActive, syncActive, categoryId] (ожидаемо: [true, true, id]).
 *
 * Тест НЕ транзакционный; до реализации красный: бина 'selfInvocationService' нет.
 */
@SpringBootTest
class TASK01Test {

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
    void publicTransactionalMethodCreatesTransaction() {
        String name = "T32-01 BEGIN";

        assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                .as("до вызова в потоке теста транзакции нет (тест не транзакционный)")
                .isFalse();

        Object[] r = capture(() -> TaskTestSupport.invoke(requireService(),
                "beginAndCommit", new Class<?>[]{String.class}, name));
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [txActive, syncActive, categoryId]").hasSize(3);
        assertThat(r[0])
                .as("внутри @Transactional-метода (вызов через прокси) транзакция активна\n" + sql)
                .isEqualTo(true);
        assertThat(r[1])
                .as("транзакционная синхронизация тоже активна").isEqualTo(true);
        Long id = (Long) r[2];
        assertThat(id).as("persist вернул id (транзакция работала)").isNotNull();

        assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                .as("после возврата вызова транзакция закрыта (commit внутри прокси)")
                .isFalse();

        assertThat(count(sql, "insert into categories"))
                .as("ровно один INSERT — сохранение категории\n" + sql).isEqualTo(1);
        Integer inDb = jdbc.queryForObject(
                "select count(*) from categories where name = ?", Integer.class, name);
        assertThat(inDb).as("категория закоммичена — строка в БД").isEqualTo(1);
    }
}
