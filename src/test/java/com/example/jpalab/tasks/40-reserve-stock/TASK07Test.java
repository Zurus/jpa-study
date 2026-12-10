package com.example.jpalab.tasks.t40;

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
 * Тема 40, задание 07 (7/10): откат резерва при ошибке следующего
 * шага. В одной транзакции: блокирующая выборка (PESSIMISTIC_WRITE)
 * -> stock -= qty -> шаг «выдать voucher», который всегда падает.
 * Исключение выходит из тела транзакции — TransactionTemplate делает
 * rollback, и вычет отменяется. Строка после отката здорова: новая
 * бронь 1 единицы (логика задания 01) проходит немедленно.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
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
        jdbc.update("delete from products where name like 'T40-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("stockReserveService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'stockReserveService'. Создайте @Service "
                    + "com.example.jpalab.service.StockReserveService в src/main/java "
                    + "(стартовый код — в README и TASK-01 темы 40).", e);
        }
    }

    private Long createProduct(String name, String price, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(new BigDecimal(price));
        p.setStockQuantity(stock);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private int dbStock(Long id) {
        return jdbc.queryForObject("select stock_quantity from products where id = ?",
                Integer.class, id);
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void rollbackOnFailingStepRestoresStock() {
        Long id = createProduct("T40-07-widget", "10.00", 10);

        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "rollbackReserveReport", new Class<?>[]{Long.class, int.class}, id, 3);

        assertThat(r).as("rollbackReserveReport должна вернуть Map с ключами "
                + "stepFailed / stockAfter / nextReserveSucceeded / stockAfterNext")
                .isNotNull();
        assertThat(r.get("stepFailed"))
                .as("шаг «voucher» упал (RuntimeException внутри транзакции)")
                .isEqualTo(true);
        assertThat(asLong(r.get("stockAfter")))
                .as("откат вернул остаток: вычет 10 - 3 отменён").isEqualTo(10L);
        assertThat(r.get("nextReserveSucceeded"))
                .as("после отката строка здорова — новая бронь 1 единицы прошла")
                .isEqualTo(true);
        assertThat(asLong(r.get("stockAfterNext"))).as("10 - 1 = 9").isEqualTo(9L);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 9").isEqualTo(9);
    }
}
