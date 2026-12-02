package com.example.jpalab.tasks.t26;

import com.example.jpalab.entity.StockMove;
import com.example.jpalab.entity.StockNote;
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

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 07 (7/10): hibernate.order_updates=true — Hibernate
 * группирует отложенные UPDATE по таблицам: чередуемые dirty-правки
 * заметок и движений в SQL превращаются в один блок UPDATE одной таблицы
 * и один блок UPDATE другой.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.order_updates=true")
class TASK07Test {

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

    private void seed(int n) {
        tx.executeWithoutResult(status -> {
            List<StockNote> notes = new ArrayList<>();
            List<StockMove> moves = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                notes.add(StockNote.of("T26-07 note " + i));
                moves.add(StockMove.of("T26-07", i));
            }
            noteRepository.saveAll(notes);
            moveRepository.saveAll(moves);
        });
    }

    @Test
    void orderUpdatesGroupsByTable() {
        int n = 5;
        seed(n);
        List<String> sql = capture(() -> {
            Integer bumped = TaskTestSupport.invoke(requireService(), "bumpAllInterleaved",
                    new Class<?>[]{int.class}, n);
            assertThat(bumped).as("bumpAllInterleaved должна вернуть число обновлённых строк")
                    .isEqualTo(2 * n);
        });
        assertThat(BatchingSupport.count(sql, BatchingSupport.UPDATE_STOCK_NOTES)).isEqualTo(n);
        assertThat(BatchingSupport.count(sql, BatchingSupport.UPDATE_STOCK_MOVES)).isEqualTo(n);
        int switches = BatchingSupport.transitions(
                sql, BatchingSupport.UPDATE_STOCK_NOTES, BatchingSupport.UPDATE_STOCK_MOVES);
        assertThat(switches)
                .as("order_updates=true: UPDATE сгруппированы по таблицам — "
                        + "в последовательности один переход между таблицами, "
                        + "а не чередование (было бы " + (2 * n - 1) + ")")
                .isEqualTo(1);
        assertThat(moveRepository.count()).isEqualTo(n);
        assertThat(noteRepository.count()).isEqualTo(n);
    }
}
