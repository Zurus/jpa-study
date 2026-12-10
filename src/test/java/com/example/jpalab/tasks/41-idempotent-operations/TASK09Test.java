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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 41, задание 09 (9/10): идемпотентная синхронизация коллекции.
 * Неатомарная (коммит на элемент) синхронизация «падает» на последнем
 * элементе первой попытки, оставляя частичное состояние; повторный
 * прогон того же payload доводит состояние до целевого без дублей.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK09Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    private static final List<String> NAMES =
            List.of("T41-09-alpha", "T41-09-beta", "T41-09-gamma");

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T41-%')");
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

    private Long createProduct(String name) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(BigDecimal.ONE);
        p.setStockQuantity(0);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void crashedSyncRerunConvergesWithoutDuplicates() {
        Long productId = createProduct("T41-09-widget");
        Object svc = requireService();

        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "idempotentCollectionSyncReport",
                new Class<?>[]{Long.class, List.class},
                productId, NAMES);
        assertThat(r).as("idempotentCollectionSyncReport возвращает Map с ключами "
                + "attempts / firstAttemptCrashed / finalItemNames / itemRowCount / duplicateNames")
                .isNotNull();
        assertThat(asLong(r.get("attempts")))
                .as("выполнен прогон + повторный прогон").isEqualTo(2L);
        assertThat(r.get("firstAttemptCrashed"))
                .as("первая попытка прервана на последнем элементе").isEqualTo(true);

        @SuppressWarnings("unchecked")
        List<String> finalNames = (List<String>) r.get("finalItemNames");
        assertThat(finalNames)
                .as("все имена из payload, ровно по одному, отсортированные")
                .containsExactly("T41-09-alpha", "T41-09-beta", "T41-09-gamma");
        assertThat(asLong(r.get("itemRowCount")))
                .as("элементов ровно как имён в payload").isEqualTo(3L);
        assertThat(asLong(r.get("duplicateNames")))
                .as("дублей имён нет").isEqualTo(0L);

        Integer rows = jdbc.queryForObject(
                "select count(*) from product_items where product_id = ?",
                Integer.class, productId);
        assertThat(rows).as("в БД ровно 3 элемента").isEqualTo(3);
        for (String name : NAMES) {
            Integer n = jdbc.queryForObject(
                    "select count(*) from product_items where product_id = ? and name = ?",
                    Integer.class, productId, name);
            assertThat(n).as("каждое имя ровно один раз: " + name).isEqualTo(1);
        }
    }
}
