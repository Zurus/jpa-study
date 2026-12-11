package com.example.jpalab.tasks.t44;

import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductStatus;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 44, задание 06 (6/10): частичный сбой: одна битая строка
 * откатывает saveAll.
 *
 * Batch атомарен: валидные INSERTы до битой строки физически
 * выполняются, но откат транзакции убирает их из БД — частичного
 * результата партии нет.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK06Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbc;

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
        jdbc.update("delete from products where name like 'T44-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("productBatchService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'productBatchService'. Создайте @Service com.example.jpalab.service.ProductBatchService "
                    + "в src/main/java (стартовый код — в README и TASK-01 темы 44).", e);
        }
    }

    private <T> T capture(java.util.function.Supplier<T> action) {
        SqlCapture.start();
        try {
            return action.get();
        } finally {
            SqlCapture.stop();
        }
    }

    private long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    void invalidRowRollsBackEntireBatch() {
        Object svc = requireService();

        Map<String, Object> r = capture(() -> TaskTestSupport.<Map<String, Object>>invoke(svc, "saveBatchWithFailure",
                new Class<?>[]{String.class, int.class, int.class}, "T44-06", 5, 2));
        List<String> sql = SqlCapture.statements();

        assertThat(r).isNotNull();
        assertThat(((Number) r.get("attempted")).intValue())
                .as("в партии 5 валидных + 1 битая").isEqualTo(6);
        assertThat(((Number) r.get("failedIndex")).intValue()).isEqualTo(2);
        assertThat(r.get("exceptionSimpleName"))
                .as("валидация Bean Validation (@PositiveOrZero) на pre-insert")
                .isEqualTo("ConstraintViolationException");
        assertThat(r.get("rolledBack"))
                .as("исключение ушло за границу tx.execute — TransactionTemplate откатил").isEqualTo(true);

        Integer rows = jdbc.queryForObject(
                "select count(*) from products where name like 'T44-06-%'", Integer.class);
        assertThat(rows).as("откат убрал ВСЮ партию: частичного результата нет").isZero();

        assertThat(count(sql, "insert into products"))
                .as("валидные P1, P2 (до битой) физически выполнились — и были откатаны")
                .isEqualTo(2);
    }
}
