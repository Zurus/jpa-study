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
 * Тема 27, задание 01 (1/10): soft delete через @SQLDelete + @Where —
 * «удаление» оставляет физическую строку в таблице с deleted = true,
 * а загрузка через JPA (findById) её больше не видит.
 */
@SpringBootTest
class TASK01Test {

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
    void softDeleteKeepsRowInDatabase() {
        Long id = save("T27-01-a", "first memo");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "softDeleteReport", new Class<?>[]{long.class}, id);

        assertThat(report).as("softDeleteReport должна вернуть Map с ключами "
                + "rowExists / deletedFlag / foundById").isNotNull();
        assertThat(report.get("rowExists"))
                .as("После «удаления» физическая строка в таблице memos должна остаться")
                .isEqualTo(true);
        assertThat(report.get("deletedFlag"))
                .as("Флаг deleted у оставшейся строки должен стать true")
                .isEqualTo(true);
        assertThat(report.get("foundById"))
                .as("Загрузка через JPA (findById) удалённую запись не видит")
                .isEqualTo(false);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select count(*) from memos where id = ?",
                Integer.class, id)).as("строка должна физически остаться").isEqualTo(1);
        assertThat(jdbc.queryForObject("select deleted from memos where id = ?",
                Boolean.class, id)).as("deleted должен стать true").isTrue();
        assertThat(memoRepository.findById(id)).as("JPA загружать её больше не должна").isEmpty();
    }
}
