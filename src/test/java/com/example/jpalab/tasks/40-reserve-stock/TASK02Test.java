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
 * Тема 40, задание 02 (2/10): попытка зарезервировать больше, чем
 * есть. Отказ «недостаточно остатка» — это результат операции (отчёт
 * reserved=false / rejected=true), а не исключение; остаток не
 * меняется; после отказа операция остаётся живой.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
 */
@SpringBootTest
class TASK02Test {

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
    void overReserveIsRejectedWithoutChange() {
        Long id = createProduct("T40-02-widget", "10.00", 5);

        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "overReserveReport", new Class<?>[]{Long.class, int.class}, id, 8);

        assertThat(r).as("overReserveReport должна вернуть Map с ключами "
                + "reserved / rejected / stockAfter").isNotNull();
        assertThat(r.get("reserved")).as("8 > 5 — бронь отклонена").isEqualTo(false);
        assertThat(r.get("rejected"))
                .as("отказ — это результат операции, а не исключение")
                .isEqualTo(true);
        assertThat(asLong(r.get("stockAfter"))).as("остаток не изменился (5)").isEqualTo(5L);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 5 — без изменений").isEqualTo(5);

        // После отклонения операция жива:
        Map<String, Object> r2 = TaskTestSupport.invoke(requireService(),
                "reserveReport", new Class<?>[]{Long.class, int.class}, id, 2);
        assertThat(r2.get("reserved")).as("2 <= 5 — бронь успешна").isEqualTo(true);
        assertThat(asLong(r2.get("stockAfter"))).as("остаток 3").isEqualTo(3L);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 3").isEqualTo(3);
    }
}
