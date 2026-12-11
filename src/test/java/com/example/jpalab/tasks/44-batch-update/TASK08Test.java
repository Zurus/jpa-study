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
 * Тема 44, задание 08 (8/10): bulk update и @Version: версия не в
 * курсе о bulk.
 *
 * Bulk-запрос не трогает колонку version: 5 строк партии изменились,
 * а версии остались 0; построчные обновления после bulk проходят без
 * ложного конфликта, но счётчик версий «недоучитывает» bulk-шаг.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK08Test {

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
    void bulkUpdateLeavesVersionColumnUntouched() {
        for (int i = 1; i <= 5; i++) {
            createProduct("T44-08-P" + i, "100.00", 1, ProductStatus.ACTIVE);
        }
        Object svc = requireService();

        Map<String, Object> r = capture(() -> TaskTestSupport.<Map<String, Object>>invoke(svc, "versionAfterBulk",
                new Class<?>[]{String.class, int.class}, "T44-08-%", 2));
        List<String> sql = SqlCapture.statements();

        assertThat(((Number) r.get("bulkAffected")).intValue()).isEqualTo(5);
        List<?> vb = (List<?>) r.get("versionsAfterBulk");
        assertThat(vb).hasSize(5).allSatisfy(v ->
                assertThat(((Number) v).longValue()).as("bulk не двигает version").isZero());
        assertThat(((Number) r.get("perRowUpdated")).intValue()).isEqualTo(2);
        List<?> vp = (List<?>) r.get("versionsAfterPerRow");
        assertThat(vp).hasSize(5);
        assertThat(((Number) vp.get(0)).longValue()).as("первая построчная: version 1").isEqualTo(1L);
        assertThat(((Number) vp.get(1)).longValue()).as("вторая построчная: version 1").isEqualTo(1L);
        for (int i = 2; i < 5; i++) {
            assertThat(((Number) vp.get(i)).longValue()).as("остальные: version 0").isZero();
        }
        assertThat(((Number) r.get("versionBumpsFromBulk")).longValue()).isZero();
        assertThat(((Number) r.get("versionBumpsFromPerRow")).longValue()).isEqualTo(2L);

        List<Object[]> rows = jdbc.query(
                "select version, stock_quantity, price from products where name like 'T44-08-%' order by id",
                (rs, i) -> new Object[]{rs.getLong(1), rs.getInt(2), rs.getBigDecimal(3)});
        assertThat(rows).as("партия в БД — 5 строк, по возрастанию id").hasSize(5);
        for (int i = 2; i < 5; i++) {
            assertThat((int) rows.get(i)[1]).as("остаток не построчных — не тронут").isEqualTo(1);
        }
        assertThat((int) rows.get(0)[1]).as("первая построчная: остаток +1").isEqualTo(2);
        assertThat((int) rows.get(1)[1]).as("вторая построчная: остаток +1").isEqualTo(2);
        for (Object[] row : rows) {
            assertThat((BigDecimal) row[2]).as("цены — после bulk").isEqualByComparingTo("200.00");
        }
        for (int i = 2; i < 5; i++) {
            assertThat((long) rows.get(i)[0]).as("версия не построчных — 0 (bulk её не двигал)").isZero();
        }

        long updates = count(sql, "update products");
        long guarded = sql.stream()
                .filter(q -> q.toLowerCase().contains("update products"))
                .filter(q -> q.toLowerCase().contains("version"))
                .count();
        assertThat(updates).as("1 bulk UPDATE + 2 построчных UPDATE").isEqualTo(3);
        assertThat(guarded).as("version-guard есть только у построчных UPDATE").isEqualTo(2);
    }
}
