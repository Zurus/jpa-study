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
 * Тема 44, задание 07 (7/10): очистка persistence context после bulk
 * update (ручной em.clear()).
 *
 * Смешанная транзакция «загрузил → bulk → работать дальше»: bulk
 * «портит» PC (кэшированные значения устарели), поэтому batch-поток
 * явно очищает его, и все последующие чтения в транзакции — свежие.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'productBatchService'.
 */
@SpringBootTest
class TASK07Test {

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
    void manualClearMakesFreshReadsAfterBulk() {
        createProduct("T44-07-P1", "100.00", 1, ProductStatus.ACTIVE);
        createProduct("T44-07-P2", "100.00", 1, ProductStatus.ACTIVE);
        createProduct("T44-07-P3", "100.00", 1, ProductStatus.ACTIVE);
        Object svc = requireService();

        Map<String, Object> r = capture(() -> TaskTestSupport.<Map<String, Object>>invoke(svc, "clearAfterBulk",
                new Class<?>[]{String.class}, "T44-07-%"));
        List<String> sql = SqlCapture.statements();

        assertThat(((Number) r.get("bulkAffected")).intValue()).isEqualTo(3);
        assertThat((BigDecimal) r.get("stalePrice"))
                .as("цена первого товара в памяти после bulk, до clear — старая")
                .isEqualByComparingTo("100.00");
        assertThat((Boolean) r.get("managedBeforeClear")).isTrue();
        assertThat((Boolean) r.get("managedAfterClear"))
                .as("после em.clear() экземпляр больше не управляемый").isFalse();
        assertThat((Boolean) r.get("sameInstanceAfterFind"))
                .as("em.find после clear вернул НОВУЮ инстанцию").isFalse();
        assertThat((BigDecimal) r.get("priceAfterClearAndFind"))
                .as("fresh-чтение после clear — цена из БД").isEqualByComparingTo("200.00");

        Integer old = jdbc.queryForObject(
                "select count(*) from products where name like 'T44-07-%' and price <> 200.00",
                Integer.class);
        assertThat(old).as("в БД все 3 товара партии переоприцованы").isZero();

        assertThat(count(sql, "update products")).as("один bulk UPDATE").isEqualTo(1);
        long selects = sql.stream()
                .filter(q -> q.toLowerCase().startsWith("select"))
                .filter(q -> q.toLowerCase().contains("from products"))
                .count();
        assertThat(selects)
                .as("загрузка партии + find ПОСЛЕ clear (без clear — кэш L1, SELECT'а не было бы)")
                .isEqualTo(2);
    }
}
