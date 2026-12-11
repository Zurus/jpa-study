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
 * Тема 44, задание 10 (10/10): ловушка — второй bulk по stale-данным
 * persistence context.
 *
 * Bulk update НЕ обновляет managed entities: второй шаг конвейера,
 * спланированный по данным из PC, нацеливает WHERE на состояние БД,
 * которого больше нет — 0 затронутых строк, без исключений.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK10Test {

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

    private Long createProduct(String name, String price, int stock, ProductStatus status) {
        return tx.execute(s -> {
            Product p = new Product();
            p.setName(name);
            p.setPrice(new BigDecimal(price));
            p.setStockQuantity(stock);
            p.setStatus(status);
            return productRepository.save(p).getId();
        });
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
    void secondBulkBasedOnStalePcDoesNothing() {
        for (int i = 1; i <= 5; i++) {
            createProduct("T44-10-P" + i, "100.00", 5, ProductStatus.ACTIVE);
        }
        Object svc = requireService();

        Map<String, Object> r = capture(() -> TaskTestSupport.<Map<String, Object>>invoke(svc, "staleBatchTrap",
                new Class<?>[]{String.class}, "T44-10-%"));
        List<String> sql = SqlCapture.statements();

        assertThat(((Number) r.get("bulk1Affected")).intValue())
                .as("bulk #1 переоприцевал всю партию").isEqualTo(5);
        assertThat(((Number) r.get("staleInMemory")).intValue())
                .as("bulk не обновляет managed entities — все 5 «по-старому»").isEqualTo(5);
        assertThat(((Number) r.get("expectedByMemory")).intValue()).isEqualTo(5);
        assertThat(((Number) r.get("bulk2Affected")).intValue())
                .as("в БД строк по старой цене 100.00 больше нет — bulk #2 не нашёл ни одной")
                .isZero();
        assertThat(r.get("trapTriggered")).as("«исправление» случилось только в памяти").isEqualTo(true);

        Object[] agg = jdbc.queryForObject(
                "select count(*), sum(stock_quantity), sum(price) from products where name like 'T44-10-%'",
                (rs, i) -> new Object[]{rs.getInt(1), rs.getBigDecimal(2), rs.getBigDecimal(3)});
        assertThat((int) agg[0]).as("партия в БД — 5 строк").isEqualTo(5);
        assertThat((BigDecimal) agg[1])
                .as("сумма остатков 25: bulk #2 не изменил ни одного остатка")
                .isEqualByComparingTo("25");
        assertThat((BigDecimal) agg[2]).as("все цены — после bulk #1").isEqualByComparingTo("1000.00");

        assertThat(count(sql, "update products"))
                .as("в конвейере именно два bulk-шага — два SQL-выражения update")
                .isEqualTo(2);
    }
}
