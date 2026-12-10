package com.example.jpalab.tasks.t41;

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
 * Тема 41, задание 10 (10/10): ловушка — наивный retry неидемпотентной
 * операции. Первая попытка списания успела (коммит), ответ «потерян»;
 * повтор без ключа списывает дельту ещё раз — итог 10 - 2×3 = 4,
 * а не 10 - 3 = 7.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK10Test {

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
        jdbc.update("delete from products where name like 'T41-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("idempotentOperationsService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'idempotentOperationsService'. Создайте @Service "
                    + "com.example.jpalab.service.IdempotentOperationsService в src/main/java "
                    + "(стартовый код — в README и TASK-01 темы 41).", e);
        }
    }

    private Long createProduct(String name, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(BigDecimal.ONE);
        p.setStockQuantity(stock);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void naiveRetryAppliesDeltaTwice() {
        Long id = createProduct("T41-10-widget", 10);
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "retryNonIdempotentTrapReport",
                new Class<?>[]{Long.class, int.class},
                id, 3);
        assertThat(r).as("retryNonIdempotentTrapReport возвращает Map с ключами "
                + "attempts / initialStock / finalStock / deltaAppliedTimes / singleAttemptStock / idempotent")
                .isNotNull();
        assertThat(asLong(r.get("attempts"))).as("две попытки списания").isEqualTo(2L);
        assertThat(asLong(r.get("initialStock"))).as("старт — 10").isEqualTo(10L);
        assertThat(asLong(r.get("finalStock")))
                .as("дельта применена дважды: 10 - 2×3 = 4").isEqualTo(4L);
        assertThat(asLong(r.get("deltaAppliedTimes")))
                .as("дельта применена два раза").isEqualTo(2L);
        assertThat(asLong(r.get("singleAttemptStock")))
                .as("одна попытка дала бы 10 - 3 = 7").isEqualTo(7L);
        assertThat(r.get("idempotent"))
                .as("операция + наивный retry не идемпотентны").isEqualTo(false);

        Integer stock = jdbc.queryForObject(
                "select stock_quantity from products where id = ?", Integer.class, id);
        assertThat(stock).as("в БД остаток 4 — дельта удвоена").isEqualTo(4);
    }
}
