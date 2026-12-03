package com.example.jpalab.tasks.t27;

import com.example.jpalab.entity.Memo;
import com.example.jpalab.repository.MemoRepository;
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

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 27, задание 09 (9/10): «лазейка» и предел soft delete — физическое
 * удаление (native DELETE) единственное, что действительно освобождает
 * уникальное значение title: после него новую заметку с тем же title
 * можно сохранить.
 */
@SpringBootTest
class TASK09Test {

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

    @Test
    void hardDeleteFreesUniqueTitle() {
        Long id = save("T27-09-a", "doomed");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteById", new Class<?>[]{long.class}, id);
        assertThat(removed).as("сначала логическое удаление").isEqualTo(1);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "hardDeleteReport", new Class<?>[]{String.class}, "T27-09-a");

        assertThat(report).as("hardDeleteReport должна вернуть Map с ключами "
                + "hardDeletedRows / titleFreedForReuse").isNotNull();
        assertThat(report.get("hardDeletedRows"))
                .as("native DELETE должен физически удалить ровно 1 строку")
                .isEqualTo(1);
        assertThat(report.get("titleFreedForReuse"))
                .as("после физического удаления title свободен — новую заметку "
                        + "с тем же title сохранить удалось")
                .isEqualTo(true);

        // Контроль состояния БД мимо JPA:
        assertThat(memoRepository.findByTitleContaining("T27-09-a"))
                .as("JPA видит ровно одну — новую активную").hasSize(1);
        assertThat(jdbc.queryForObject(
                "select count(*) from memos where title = 'T27-09-a'",
                Integer.class)).as("физических строк с этим title — одна").isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "select deleted from memos where title = 'T27-09-a'",
                Boolean.class)).as("и она активная").isFalse();
    }
}
