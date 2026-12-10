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
 * Тема 40, задание 01 (1/10): простое резервирование остатка.
 * Операция «check-then-act» (остаток >= qty? → минус qty) выполняется
 * в одной транзакции над строкой, прочитанной блокирующей выборкой
 * (PESSIMISTIC_WRITE). Метод возвращает отчёт, а не boolean.
 *
 * Тест НЕ транзакционный: реальные транзакции — только внутри
 * студенческого сервиса (TransactionTemplate). До реализации тест
 * красный: в контексте нет бина 'stockReserveService'.
 */
@SpringBootTest
class TASK01Test {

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
    void simpleReserveDecrementsStock() {
        Long id = createProduct("T40-01-widget", "10.00", 10);

        Map<String, Object> r1 = TaskTestSupport.invoke(requireService(),
                "reserveReport", new Class<?>[]{Long.class, int.class}, id, 3);

        assertThat(r1).as("reserveReport должна вернуть Map с ключами "
                + "reserved / stockAfter").isNotNull();
        assertThat(r1.get("reserved")).as("остаток 10 >= 3 — бронь успешна").isEqualTo(true);
        assertThat(asLong(r1.get("stockAfter"))).as("остаток после брони = 7").isEqualTo(7L);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 7").isEqualTo(7);

        Map<String, Object> r2 = TaskTestSupport.invoke(requireService(),
                "reserveReport", new Class<?>[]{Long.class, int.class}, id, 4);

        assertThat(r2.get("reserved")).as("повторная бронь: 7 >= 4").isEqualTo(true);
        assertThat(asLong(r2.get("stockAfter"))).as("остаток после второй брони = 3").isEqualTo(3L);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 3").isEqualTo(3);
    }
}
