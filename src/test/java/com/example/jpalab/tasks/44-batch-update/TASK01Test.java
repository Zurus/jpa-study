package com.example.jpalab.tasks.t44;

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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 44, задание 01 (1/10): saveAll() на партию Products.
 *
 * Batch-вставка: логически одна операция над списком, но у Product
 * (IDENTITY) каждый INSERT выполняется немедленно при persist — id
 * выдаются сразу, Auditing заполняет created_at/updated_at,
 * @Version стартует с 0.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK01Test {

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
    void saveAllPersistsWholeBatchWithIds() {
        Object svc = requireService();

        List<Long> ids = capture(() -> TaskTestSupport.<List<Long>>invoke(svc, "saveBatch",
                new Class<?>[]{String.class, int.class}, "T44-01", 5));
        List<String> sql = SqlCapture.statements();

        assertThat(ids).as("saveBatch возвращает список id партии").hasSize(5);
        assertThat(ids).as("IDENTITY: id назначены сразу при сохранении")
                .allSatisfy(id -> assertThat(id).isNotNull());
        assertThat(ids).as("id партии — различные").doesNotHaveDuplicates();

        Integer rows = jdbc.queryForObject(
                "select count(*) from products where name like 'T44-01-%'", Integer.class);
        assertThat(rows).as("в БД ровно 5 строк партии").isEqualTo(5);

        Integer bad = jdbc.queryForObject(
                "select count(*) from products where name like 'T44-01-%' and ("
                        + "price <> 100.00 or stock_quantity <> 5 or status <> 'ACTIVE' "
                        + "or version <> 0 or created_at is null)", Integer.class);
        assertThat(bad).as("вся партия: цена 100.00, остаток 5, status ACTIVE, "
                + "version 0, created_at заполнен Auditing").isZero();

        assertThat(count(sql, "insert into products"))
                .as("5 товаров = 5 SQL-выражений insert into products")
                .isEqualTo(5);
        assertThat(count(sql, "update products")).as("в batch-вставке нет UPDATE").isZero();
        assertThat(count(sql, "delete from products")).as("в batch-вставке нет DELETE").isZero();
    }
}
