package com.example.jpalab.tasks.t27;

import com.example.jpalab.entity.Memo;
import com.example.jpalab.repository.MemoRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 27, задание 02 (2/10): форма SQL soft delete — в перехваченном
 * SQL ровно ОДНО выражение UPDATE memos (с установкой deleted) и НОЛЬ
 * выражений DELETE FROM memos.
 */
@SpringBootTest
class TASK02Test {

    private static final Pattern UPDATE_MEMOS = Pattern.compile(
            "^update\\s+memos\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern DELETE_MEMOS = Pattern.compile(
            "^delete\\s+from\\s+memos\\b", Pattern.CASE_INSENSITIVE);

    @Autowired
    private MemoRepository memoRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> memoRepository.deleteAll());
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("softDeleteService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'softDeleteService'. Создайте @Service "
                    + "com.example.jpalab.service.SoftDeleteService в src/main/java.", e);
        }
    }

    private Long save(String title, String body) {
        return tx.execute(status -> memoRepository.save(new Memo(title, body)).getId());
    }

    private List<String> capture(Runnable action) {
        SqlCapture.start();
        try {
            action.run();
        } finally {
            SqlCapture.stop();
        }
        return SqlCapture.statements();
    }

    private static int count(List<String> sql, Pattern pattern) {
        int n = 0;
        for (String s : sql) {
            if (pattern.matcher(s.replaceAll("\\s+", " ").trim()).find()) {
                n++;
            }
        }
        return n;
    }

    @Test
    void softDeleteIsUpdateNotDelete() {
        Long id = save("T27-02-a", "second memo");

        List<String> sql = capture(() -> {
            Integer removed = TaskTestSupport.invoke(requireService(),
                    "softDeleteById", new Class<?>[]{long.class}, id);
            assertThat(removed).as("метод должен вернуть 1 — запись была «удалена» логически")
                    .isEqualTo(1);
        });
        assertThat(count(sql, UPDATE_MEMOS))
                .as("soft delete должен отправить ровно одно выражение UPDATE memos "
                        + "(с установкой deleted)")
                .isEqualTo(1);
        assertThat(count(sql, DELETE_MEMOS))
                .as("физического DELETE FROM memos быть не должно")
                .isZero();
        assertThat(jdbc.queryForObject("select count(*) from memos where id = ?",
                Integer.class, id)).as("строка осталась в БД").isEqualTo(1);
        assertThat(jdbc.queryForObject("select deleted from memos where id = ?",
                Boolean.class, id)).as("deleted=true").isTrue();
    }
}
