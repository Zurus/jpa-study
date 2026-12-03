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
 * Тема 27, задание 05 (5/10): контраст soft delete — после em.remove
 * запись НЕМЕДЛЕННО исчезает из persistence context (повторный find
 * в той же транзакции уже не находит её), но физическая строка
 * продолжает жить в БД с deleted = true.
 */
@SpringBootTest
class TASK05Test {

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
    void removedMemoGoneFromContextButAliveInDatabase() {
        Long id = save("T27-05-a", "context vs database");

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "sameTxVisibilityReport", new Class<?>[]{long.class}, id);

        assertThat(report).as("sameTxVisibilityReport должна вернуть Map с ключами "
                + "beforeRemove / visibleInSameTx / visibleAfterCommit / rowStillInDatabase")
                .isNotNull();
        assertThat(report.get("beforeRemove"))
                .as("до удаления запись в persistence context есть")
                .isEqualTo(true);
        assertThat(report.get("visibleInSameTx"))
                .as("повторный find в ТОЙ ЖЕ транзакции сразу после em.remove "
                        + "уже ничего не находит — запись «мертва» для контекста")
                .isEqualTo(false);
        assertThat(report.get("visibleAfterCommit"))
                .as("после commit через репозиторий её тоже не найти")
                .isEqualTo(false);
        assertThat(report.get("rowStillInDatabase"))
                .as("но физическая строка в БД жива (deleted=true)")
                .isEqualTo(true);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select count(*) from memos where id = ?",
                Integer.class, id)).as("строка на месте").isEqualTo(1);
        assertThat(jdbc.queryForObject("select deleted from memos where id = ?",
                Boolean.class, id)).isTrue();
    }
}
