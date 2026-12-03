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
 * Тема 27, задание 03 (3/10): @Where фильтрует удалённые записи во ВСЕХ
 * JPA-запросах (связанный поиск репозитория, JPQL count) — но НЕ в
 * native-запросах, которые видят все строки таблицы.
 */
@SpringBootTest
class TASK03Test {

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
    void whereHidesDeletedFromJpaQueries() {
        save("T27-03-a1", "b");
        Long a2 = save("T27-03-a2", "b");
        save("T27-03-a3", "b");
        save("T27-03-x", "b");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteById", new Class<?>[]{long.class}, a2);
        assertThat(removed).as("метод задания 02 должен «удалить» T27-03-a2").isEqualTo(1);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "visibilityReport", new Class<?>[]{String.class}, "T27-03-a");

        assertThat(report).as("visibilityReport должна вернуть Map с ключами "
                + "activeByFinder / activeByJpql / allByNative").isNotNull();
        assertThat(report.get("activeByFinder"))
                .as("связанный поиск репозитория видит только НЕ удалённые "
                        + "(a1 и a3 — a2 уже удалена)")
                .isEqualTo(2);
        assertThat(report.get("activeByJpql"))
                .as("JPQL count с @Where также не видит удалённую")
                .isEqualTo(2L);
        assertThat(report.get("allByNative"))
                .as("native-запрос не знает про @Where и видит все 3 строки")
                .isEqualTo(3L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from memos where title like 'T27-03-a%'",
                Integer.class)).as("в БД 3 строки (2 активные + 1 удалённая)").isEqualTo(3);
        assertThat(memoRepository.findByTitleContaining("T27-03-a"))
                .as("а JPA отдаёт 2").hasSize(2);
    }
}
