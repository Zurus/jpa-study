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
 * Тема 27, задание 04 (4/10): восстановление soft-deleted записи —
 * native UPDATE возвращает deleted = false, и запись снова видна JPA
 * с теми же id, title и body.
 */
@SpringBootTest
class TASK04Test {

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
    void restoreMakesMemoVisibleAgain() {
        Long id = save("T27-04-memo", "body to be restored");

        Integer removed = TaskTestSupport.invoke(requireService(),
                "softDeleteById", new Class<?>[]{long.class}, id);
        assertThat(removed).as("сначала логически удаляем").isEqualTo(1);
        assertThat(memoRepository.findById(id))
                .as("после soft delete JPA её не видит").isEmpty();

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "restoreReport", new Class<?>[]{long.class}, id);

        assertThat(report).as("restoreReport должна вернуть Map с ключами "
                + "restoredRows / nowVisible / title / deletedFlag").isNotNull();
        assertThat(report.get("restoredRows"))
                .as("native UPDATE должен затронуть ровно 1 строку")
                .isEqualTo(1);
        assertThat(report.get("nowVisible"))
                .as("после восстановления запись снова видна через findById")
                .isEqualTo(true);
        assertThat(report.get("title"))
                .as("id и содержимое не изменились — это та же запись")
                .isEqualTo("T27-04-memo");
        assertThat(report.get("deletedFlag"))
                .as("в БД у строки снова deleted=false")
                .isEqualTo(false);

        Memo restored = memoRepository.findById(id)
                .orElseThrow(() -> new AssertionError("запись должна быть снова видна"));
        assertThat(restored.getBody()).isEqualTo("body to be restored");
    }
}
