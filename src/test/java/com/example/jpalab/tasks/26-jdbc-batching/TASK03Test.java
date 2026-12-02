package com.example.jpalab.tasks.t26;

import com.example.jpalab.repository.StockMoveIdentityRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.BatchingSupport;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 03 (3/10): IDENTITY-ключ ломает батчинг INSERT —
 * каждый INSERT выполняется немедленно, чтобы получить сгенерированный id,
 * поэтому batch_size и @BatchSize не помогают: 20 строк = 20 SQL-выражений.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.jdbc.batch_size=10")
class TASK03Test {

    @Autowired
    private StockMoveIdentityRepository identityRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> identityRepository.deleteAll());
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("jdbcBatchingService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'jdbcBatchingService'. Создайте @Service "
                    + "com.example.jpalab.service.JdbcBatchingService в src/main/java.", e);
        }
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

    @Test
    void identityInsertsAreNeverBatched() {
        int n = 20;
        List<String> sql = capture(() -> {
            Integer saved = TaskTestSupport.invoke(requireService(), "saveIdentityMoves",
                    new Class<?>[]{int.class}, n);
            assertThat(saved).as("saveIdentityMoves должна вернуть число сохранённых строк")
                    .isEqualTo(n);
        });
        assertThat(BatchingSupport.count(sql, BatchingSupport.INSERT_STOCK_MOVES_IDENTITY))
                .as("IDENTITY: INSERT нельзя отложить до flush — каждый выполняется отдельным SQL")
                .isEqualTo(n);
        assertThat(identityRepository.count()).isEqualTo(n);
    }
}
