package com.example.jpalab.tasks.t26;

import com.example.jpalab.entity.StockMove;
import com.example.jpalab.repository.StockMoveRepository;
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

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 04 (4/10): dirty-UPDATE managed-сущностей тоже батчатся —
 * 20 UPDATE одной таблицы с batch_size=10 уходят в БД ОДНИМ SQL-выражением.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.jdbc.batch_size=10")
class TASK04Test {

    private static final String SYMBOL = "T26-04";

    @Autowired
    private StockMoveRepository moveRepository;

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
        tx.executeWithoutResult(status -> moveRepository.deleteAll());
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

    private void seed(int n) {
        tx.executeWithoutResult(status -> {
            List<StockMove> items = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                items.add(StockMove.of(SYMBOL, 0));
            }
            moveRepository.saveAll(items);
        });
    }

    @Test
    void managedUpdatesAreBatched() {
        int n = 20;
        seed(n);
        List<String> sql = capture(() -> {
            Integer bumped = TaskTestSupport.invoke(requireService(), "bumpMoves",
                    new Class<?>[]{String.class}, SYMBOL);
            assertThat(bumped).as("bumpMoves должна вернуть число обновлённых строк").isEqualTo(n);
        });
        assertThat(BatchingSupport.count(sql, BatchingSupport.UPDATE_STOCK_MOVES))
                .as("20 dirty-UPDATE с batch_size=10 складываются в 1 SQL-выражение")
                .isEqualTo(1);
        List<StockMove> all = moveRepository.findBySymbol(SYMBOL);
        assertThat(all).hasSize(n);
        assertThat(all).allSatisfy(m ->
                assertThat(m.getDelta()).as("delta каждой строки увеличен на 1").isEqualTo(1));
    }
}
