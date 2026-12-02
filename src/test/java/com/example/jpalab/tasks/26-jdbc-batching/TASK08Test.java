package com.example.jpalab.tasks.t26;

import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 08 (8/10): считать ИСТИННЫЕ JDBC-батчи.
 * Студент собирает собственный SessionFactory (H2 in-memory,
 * hibernate.jdbc.batch_size из аргумента) и собственный ConnectionProvider,
 * который в jdbc-прокси перехватывает PreparedStatement.executeBatch().
 * 25 INSERT при batch_size=10 = 3 executeBatch (10+10+5),
 * 30 = 3, 11 = 2, 10 = 1, 25 при batch_size=5 = 5.
 */
@SpringBootTest
class TASK08Test {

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

    private long countBatches(int n, int batchSize) {
        Number r = TaskTestSupport.invoke(requireService(), "countInsertBatches",
                new Class<?>[]{int.class, int.class}, n, batchSize);
        assertThat(r).as("countInsertBatches должна вернуть число (int/long)").isNotNull();
        return r.longValue();
    }

    @Test
    void executeBatchCountMatchesCeilDivision() {
        assertThat(countBatches(25, 10))
                .as("25 INSERT, batch_size=10 → батчи 10+10+5 = 3 executeBatch()").isEqualTo(3L);
        assertThat(countBatches(30, 10))
                .as("30 INSERT, batch_size=10 → ровно 3 полных батча").isEqualTo(3L);
        assertThat(countBatches(11, 10))
                .as("11 INSERT, batch_size=10 → 10+1 = 2 executeBatch()").isEqualTo(2L);
        assertThat(countBatches(10, 10))
                .as("10 INSERT, batch_size=10 → ровно 1 executeBatch()").isEqualTo(1L);
        assertThat(countBatches(25, 5))
                .as("25 INSERT, batch_size=5 → 5 executeBatch()").isEqualTo(5L);
    }
}
