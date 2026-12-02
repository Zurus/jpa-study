package com.example.jpalab.tasks.t26;

import com.example.jpalab.repository.StockMoveRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 02 (2/10): включение hibernate.jdbc.batch_size=10 —
 * 30 INSERT одной сущности уходят в БД ОДНИМ prepared statement,
 * а логических вставок в статистике по-прежнему 30.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.jdbc.batch_size=10")
class TASK02Test {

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

    @Test
    void oneStatementForThirtyBatchedInserts() {
        int n = 30;
        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "insertSqlReport", new Class<?>[]{int.class}, n);
        assertThat(report).as("insertSqlReport должна вернуть Map-отчёт").isNotNull();
        assertThat(((Number) report.get("rows")).intValue())
                .as("rows: в БД должно оказаться ровно n строк").isEqualTo(n);
        assertThat(moveRepository.count()).isEqualTo(n);
        assertThat(((Number) report.get("insertStatements")).intValue())
                .as("insertStatements: с batch_size=10 всё окно INSERT укладывается в 1 SQL-выражение")
                .isEqualTo(1);
        assertThat(((Number) report.get("logicalInserts")).longValue())
                .as("logicalInserts: статистика Hibernate знает о всех логических вставках")
                .isEqualTo(n);
    }
}
