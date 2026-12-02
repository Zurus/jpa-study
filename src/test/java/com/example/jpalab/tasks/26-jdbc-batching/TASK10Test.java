package com.example.jpalab.tasks.t26;

import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 10 (10/10): финальный контраст на уровне JDBC.
 * Один SessionFactory, две сущности: SEQUENCE-вставки (StockMove)
 * укладываются в ceil(n/10) executeBatch, а IDENTITY-вставки
 * (StockMoveIdentity) — по одной executeUpdate на строку,
 * executeBatch() для них не вызывается НИ разу.
 */
@SpringBootTest
class TASK10Test {

    @Autowired
    private ApplicationContext applicationContext;

    private Object requireService() {
        try {
            return applicationContext.getBean("jdbcBatchingService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'jdbcBatchingService'. Создайте @Service "
                    + "com.example.jpalab.service.JdbcBatchingService в src/main/java.", e);
        }
    }

    private Map<String, Object> report(int n, int batchSize) {
        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "identityVsSequenceReport", new Class<?>[]{int.class, int.class}, n, batchSize);
        assertThat(r).as("identityVsSequenceReport должна вернуть Map-отчёт").isNotNull();
        return r;
    }

    private long get(Map<String, Object> r, String key) {
        assertThat(r.get(key)).as("отчёт должен содержать ключ '" + key + "'").isNotNull();
        return ((Number) r.get(key)).longValue();
    }

    @Test
    void sequenceBatchesIdentityDoesNot() {
        Map<String, Object> r1 = report(30, 10);
        assertThat(get(r1, "seqRows")).as("в таблице stock_moves ровно 30 строк").isEqualTo(30L);
        assertThat(get(r1, "idRows")).as("в таблице stock_moves_identity ровно 30 строк").isEqualTo(30L);
        assertThat(get(r1, "seqInsertBatches"))
                .as("SEQUENCE: 30 INSERT при batch_size=10 → 3 executeBatch").isEqualTo(3L);
        assertThat(get(r1, "idInsertBatches"))
                .as("IDENTITY: каждый INSERT немедленный, executeBatch не вызывается").isEqualTo(0L);

        Map<String, Object> r2 = report(20, 10);
        assertThat(get(r2, "seqRows")).isEqualTo(20L);
        assertThat(get(r2, "idRows")).isEqualTo(20L);
        assertThat(get(r2, "seqInsertBatches")).as("SEQUENCE: 20 INSERT → 2 executeBatch").isEqualTo(2L);
        assertThat(get(r2, "idInsertBatches")).as("IDENTITY: executeBatch не вызывается").isEqualTo(0L);
    }
}
