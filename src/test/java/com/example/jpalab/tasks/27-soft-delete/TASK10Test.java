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
 * Тема 27, задание 10 (10/10): сводный «риск-отчёт» soft delete для
 * семейства записей: логические удаления, блокировка уникального
 * title, мгновенное «исчезновение» из persistence context при
 * физическом остатке в БД, и финальный native DELETE.
 */
@SpringBootTest
class TASK10Test {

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
    void softDeleteRiskReport() {
        // Фоновая запись вне семейства — не должна попасть в отчёт.
        save("T27-10-outside", "not part of the family");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "softDeleteRiskReport", new Class<?>[]{int.class}, 6);

        assertThat(report).as("softDeleteRiskReport должна вернуть Map с ключами "
                + "created / logicallyDeleted / hardDeletedRows / reuseBlocked "
                + "/ visibleInSameTx / goneFromRepository / activeByJpql / allByNative")
                .isNotNull();
        assertThat(report.get("created"))
                .as("в семействе T27-10-r* создано 6 записей").isEqualTo(6);
        assertThat(report.get("logicallyDeleted"))
                .as("логически удалено 4: первые n/2 = 3 плюс последняя")
                .isEqualTo(4);
        assertThat(report.get("hardDeletedRows"))
                .as("один физический DELETE затронул 1 строку")
                .isEqualTo(1);
        assertThat(report.get("reuseBlocked"))
                .as("занять title логически удалённой записи не удалось")
                .isEqualTo(true);
        assertThat(report.get("visibleInSameTx"))
                .as("повторный find в той же транзакции после em.remove — null")
                .isEqualTo(false);
        assertThat(report.get("goneFromRepository"))
                .as("после commit репозиторий последнюю запись не видит")
                .isEqualTo(true);
        assertThat(report.get("activeByJpql"))
                .as("активных в семействе осталось 2 (6 - 4)")
                .isEqualTo(2L);
        assertThat(report.get("allByNative"))
                .as("физических строк в семействе 5 (6 - 1 hard delete)")
                .isEqualTo(5L);

        // Контроль состояния БД мимо JPA:
        assertThat(memoRepository.findByTitleContaining("T27-10-r"))
                .as("JPA видит 2 активные записи семейства").hasSize(2);
        assertThat(jdbc.queryForObject(
                "select count(*) from memos where title like 'T27-10-r%'",
                Integer.class)).as("по всему семейству физически 5").isEqualTo(5);
        assertThat(jdbc.queryForObject(
                "select count(*) from memos where title like 'T27-10-r%' and deleted",
                Integer.class)).as("и среди них 3 с deleted=true").isEqualTo(3);
    }
}
