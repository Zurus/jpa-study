package com.example.jpalab.tasks.t26;

import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 09 (9/10): полный отчёт по JDBC-батчам на своём
 * SessionFactory: 25 INSERT + 25 dirty-UPDATE при batch_size=10 дают
 * по 3 executeBatch на вставки и обновления, при этом статистика
 * Hibernate видит 25 логических UPDATE.
 */
@SpringBootTest
class TASK09Test {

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
        Map<String, Object> r = TaskTestSupport.invoke(requireService(), "updateBatchesReport",
                new Class<?>[]{int.class, int.class}, n, batchSize);
        assertThat(r).as("updateBatchesReport должна вернуть Map-отчёт").isNotNull();
        return r;
    }

    private long get(Map<String, Object> r, String key) {
        assertThat(r.get(key)).as("отчёт должен содержать ключ '" + key + "'").isNotNull();
        return ((Number) r.get(key)).longValue();
    }

    @Test
    void insertAndUpdateBatchesReport() {
        Map<String, Object> r1 = report(25, 10);
        assertThat(get(r1, "rows")).as("rows=25").isEqualTo(25L);
        assertThat(get(r1, "insertBatches")).as("25 INSERT → 3 executeBatch").isEqualTo(3L);
        assertThat(get(r1, "updateBatches")).as("25 UPDATE → 3 executeBatch").isEqualTo(3L);
        assertThat(get(r1, "logicalUpdates")).as("статистика: 25 логических UPDATE").isEqualTo(25L);

        Map<String, Object> r2 = report(15, 10);
        assertThat(get(r2, "rows")).isEqualTo(15L);
        assertThat(get(r2, "insertBatches")).as("15 INSERT → 2 executeBatch (10+5)").isEqualTo(2L);
        assertThat(get(r2, "updateBatches")).as("15 UPDATE → 2 executeBatch (10+5)").isEqualTo(2L);
        assertThat(get(r2, "logicalUpdates")).isEqualTo(15L);
    }
}
