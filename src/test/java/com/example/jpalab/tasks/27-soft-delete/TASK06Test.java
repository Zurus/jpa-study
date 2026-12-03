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
 * Тема 27, задание 06 (6/10): риск soft delete — уникальность.
 * Soft-deleted строка продолжает занимать значение unique-колонки
 * title: сохранить новую заметку с тем же title не удаётся.
 */
@SpringBootTest
class TASK06Test {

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
    void softDeletedTitleBlocksReuse() {
        Long id = save("T27-06-promo", "old promo");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteById", new Class<?>[]{long.class}, id);
        assertThat(removed).as("сначала логически удаляем").isEqualTo(1);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "titleReuseReport", new Class<?>[]{String.class}, "T27-06-promo");

        assertThat(report).as("titleReuseReport должна вернуть Map с ключами "
                + "reuseAllowed / activeWithTitle / allWithTitle").isNotNull();
        assertThat(report.get("reuseAllowed"))
                .as("уникальный title, занятый удалённой строкой, занять нельзя")
                .isEqualTo(false);
        assertThat(report.get("activeWithTitle"))
                .as("активных записей с этим title нет")
                .isEqualTo(0L);
        assertThat(report.get("allWithTitle"))
                .as("а физически строка с этим title одна (deleted=true)")
                .isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from memos where title = 'T27-06-promo'",
                Integer.class)).as("новая строка не создалась — всего 1").isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "select deleted from memos where title = 'T27-06-promo'",
                Boolean.class)).as("и это старая, удалённая").isTrue();
    }
}
