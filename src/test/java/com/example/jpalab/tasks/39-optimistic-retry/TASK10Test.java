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
 * Тема 39, задание 10 (10/10, ловушка): retry может ДУБЛИРОВАТЬ побочный
 * эффект. Побочный эффект (запись в operation_logs) коммитится в
 * собственном commit'е ПЕРЕД каждой попыткой. Наивный паттерн: эффект
 * выполняется безоговорочно — попытка 1 (конфликт) и попытка 2 (успех)
 * оставляют ДВЕ записи при том, что списание произошло один раз.
 * Безопасный паттерн (idempotency-ключ вокруг эффекта): повторный
 * эффект не создаётся — запись одна.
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
    void naiveRetryDuplicatesSideEffect() {
        Long naiveId = createProduct("T39-10-naive", "10.00", 100);
        Long safeId = createProduct("T39-10-safe", "10.00", 100);

        Map<String, Object> report = TaskTestSupport.invoke(requireService(),
                "sideEffectTrapReport",
                new Class<?>[]{Long.class, Long.class, int.class},
                naiveId, safeId, 4);

        assertThat(report).as("sideEffectTrapReport должна вернуть Map с ключами "
                + "naiveSideEffectRows / safeSideEffectRows / naiveStockCorrect / "
                + "safeStockCorrect / sideEffectDuplicated").isNotNull();
        assertThat(asLong(report.get("naiveSideEffectRows")))
                .as("наивный паттерн: эффект записан в каждой из 2 попыток").isEqualTo(2L);
        assertThat(asLong(report.get("safeSideEffectRows")))
                .as("безопасный паттерн (idempotency-ключ): эффект записан один раз")
                .isEqualTo(1L);
        assertThat(report.get("naiveStockCorrect"))
                .as("наивная фаза: списание произошло ровно один раз (100 - 4 = 96)")
                .isEqualTo(true);
        assertThat(report.get("safeStockCorrect"))
                .as("безопасная фаза: списание произошло ровно один раз (100 - 4 = 96)")
                .isEqualTo(true);
        assertThat(report.get("sideEffectDuplicated"))
                .as("ловушка подтверждена: побочный эффект продублирован, хотя данные верны")
                .isEqualTo(true);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject(
                "select count(*) from operation_logs where product_id = ?",
                Long.class, naiveId)).as("наивный товар: 2 записи эффекта").isEqualTo(2L);
        assertThat(jdbc.queryForObject(
                "select count(*) from operation_logs where product_id = ?",
                Long.class, safeId)).as("безопасный товар: 1 запись эффекта").isEqualTo(1L);
        assertThat(jdbc.queryForObject(
                "select stock_quantity from products where id = ?",
                Integer.class, naiveId)).as("наивный stock = 96").isEqualTo(96);
        assertThat(jdbc.queryForObject(
                "select stock_quantity from products where id = ?",
                Integer.class, safeId)).as("безопасный stock = 96").isEqualTo(96);
    }
}
