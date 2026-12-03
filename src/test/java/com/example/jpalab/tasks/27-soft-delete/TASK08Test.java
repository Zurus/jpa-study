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
 * Тема 27, задание 08 (8/10): риск soft delete — стоимость.
 * «Массовое» логическое удаление N записей — это N отдельных UPDATE
 * (по одному на сущность, через em.remove), а не одно bulk-выражение:
 * 5 записей = 5 UPDATE memos и 0 DELETE.
 */
@SpringBootTest
class TASK08Test {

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
    void bulkSoftDeleteIsNUpdatesNotBulkDelete() {
        for (int i = 1; i <= 5; i++) {
            save("T27-08-b" + i, "bulk " + i);
        }
        save("T27-08-other", "must survive");

        List<String> sql = capture(() -> {
            Integer removed = TaskTestSupport.invoke(requireService(),
                    "bulkSoftDeleteByTitlePrefix", new Class<?>[]{String.class}, "T27-08-b%");
            assertThat(removed).as("метод должен вернуть число «удалённых» записей").isEqualTo(5);
        });
        assertThat(count(sql, UPDATE_MEMOS))
                .as("логическое удаление = по UPDATE на каждую сущность (5 строк — 5 UPDATE)")
                .isEqualTo(5);
        assertThat(count(sql, DELETE_MEMOS))
                .as("физических DELETE не должно быть")
                .isZero();

        // Контроль состояния БД:
        assertThat(memoRepository.findByTitleContaining("T27-08-b"))
                .as("JPA все 5 уже не видит").isEmpty();
        assertThat(memoRepository.findByTitleStartingWith("T27-08-other"))
                .as("чужая заметка не тронута").hasSize(1);
        assertThat(jdbc.queryForObject(
                "select count(*) from memos where title like 'T27-08-b%' and deleted",
                Integer.class)).as("все 5 строк в БД с deleted=true").isEqualTo(5);
    }
}
