package com.example.jpalab.tasks.t39;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 39, задание 07 (7/10): retry для неидемпотентной операции, когда
 * два «запроса» с ОДНИМ idempotency-ключом гонятся. «Запрос 1» успел
 * увидеть «ключа нет» и забрал копию товара на версии v0; «запрос 2»
 * выиграл гонку: списал и зафиксировал ключ (v0 -> v1). Попытка «запроса
 * 1» закоммитить терпит конфликт (копия устарела); после конфликта
 * «запрос 1» перечитывает ключ — он уже занят — и переходит в replay:
 * повторного списания НЕ происходит. Списание — ровно одно.
 */
@SpringBootTest
class TASK07Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from operation_logs");
        jdbc.update("delete from idempotency_records");
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T39-%')");
        jdbc.update("delete from products where name like 'T39-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("optimisticRetryService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'optimisticRetryService'. Создайте @Service "
                    + "com.example.jpalab.service.OptimisticRetryService в src/main/java "
                    + "(стартовый код — в README и TASK-01 темы 39).", e);
        }
    }

    private Long createProduct(String name, String price, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(new BigDecimal(price));
        p.setStockQuantity(stock);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void racingSameKeyResolvesToSingleExecution() {
        Long id = createProduct("T39-07-widget", "10.00", 100);
        String key = "T39-07-KEY";

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "racingKeysReport",
                new Class<?>[]{String.class, Long.class, int.class},
                key, id, 5);

        assertThat(report).as("racingKeysReport должна вернуть Map с ключами "
                + "conflictCaught / conflictExceptionName / replayed / stock / recordCountByKey")
                .isNotNull();
        assertThat(report.get("conflictCaught"))
                .as("попытка «запроса 1» завершилась версионным конфликтом").isEqualTo(true);
        assertThat(report.get("conflictExceptionName"))
                .as("конфликт — версионное исключение (ObjectOptimisticLockingFailureException "
                        + "на границе репозитория или OptimisticLockException на границе em.merge)")
                .isIn("ObjectOptimisticLockingFailureException", "OptimisticLockingFailureException",
                        "OptimisticLockException");
        assertThat(report.get("replayed"))
                .as("после конфликта «запрос 1» видит занятый ключ и переходит в replay")
                .isEqualTo(true);
        assertThat(asLong(report.get("stock")))
                .as("списано ровно одно списание: 100 - 5 = 95 (не 90)").isEqualTo(95L);
        assertThat(asLong(report.get("recordCountByKey")))
                .as("по ключу в таблице ровно одна запись — победителя гонки").isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select stock_quantity from products where id = ?",
                Integer.class, id)).as("stock = 95 (одно списание)").isEqualTo(95);
        assertThat(jdbc.queryForObject(
                "select count(*) from idempotency_records where op_key = ?",
                Long.class, key)).as("одна запись по ключу").isEqualTo(1L);
    }
}
