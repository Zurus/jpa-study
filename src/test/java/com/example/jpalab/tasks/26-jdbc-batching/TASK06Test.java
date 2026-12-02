package com.example.jpalab.tasks.t26;

import com.example.jpalab.repository.StockMoveRepository;
import com.example.jpalab.repository.StockNoteRepository;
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
 * Тема 26, задание 06 (6/10): hibernate.order_inserts=true — Hibernate
 * группирует отложенные INSERT по таблицам: чередование persist
 * заметка/движение/заметка/движение... в SQL превращается в один блок
 * INSERT stock_notes и один блок INSERT stock_moves.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.order_inserts=true")
class TASK06Test {

    @Autowired
    private StockMoveRepository moveRepository;

    @Autowired
    private StockNoteRepository noteRepository;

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
        tx.executeWithoutResult(status -> {
            moveRepository.deleteAll();
            noteRepository.deleteAll();
        });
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
    void orderInsertsGroupsByTable() {
        int n = 5;
        List<String> sql = capture(() -> {
            Integer saved = TaskTestSupport.invoke(requireService(), "saveInterleaved",
                    new Class<?>[]{int.class}, n);
            assertThat(saved).as("saveInterleaved должна вернуть число сохранённых строк")
                    .isEqualTo(2 * n);
        });
        assertThat(BatchingSupport.count(sql, BatchingSupport.INSERT_STOCK_NOTES)).isEqualTo(n);
        assertThat(BatchingSupport.count(sql, BatchingSupport.INSERT_STOCK_MOVES)).isEqualTo(n);
        int switches = BatchingSupport.transitions(
                sql, BatchingSupport.INSERT_STOCK_NOTES, BatchingSupport.INSERT_STOCK_MOVES);
        assertThat(switches)
                .as("order_inserts=true: INSERT сгруппированы по таблицам — "
                        + "в последовательности один переход между таблицами "
                        + "(N...NM...M), а не чередование N M N M ... (было бы " + (2 * n - 1) + ")")
                .isEqualTo(1);
        assertThat(moveRepository.count()).isEqualTo(n);
        assertThat(noteRepository.count()).isEqualTo(n);
    }
}
