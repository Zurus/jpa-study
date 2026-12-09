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
 * Тема 39, задание 06 (6/10): повторный вызов с тем же idempotency-ключом.
 * Само по себе списание (stock -= delta) НЕ идемпотентно — второй вызов
 * списал бы ещё раз. Idempotency-ключ это предотвращает: первый вызов
 * выполняет операцию и фиксирует ключ с результатом; повторный вызов с
 * тем же ключом НЕ выполняет операцию и возвращает сохранённый результат
 * (replay). Списание происходит ровно один раз.
 */
@SpringBootTest
class TASK06Test {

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
    void sameKeyReplaysWithoutReexecuting() {
        Long id = createProduct("T39-06-widget", "10.00", 100);
        String key = "T39-06-KEY";

        Map<String, Object> first = TaskTestSupport.invoke(requireService(),
                "keyedOperationReport",
                new Class<?>[]{String.class, Long.class, int.class},
                key, id, 7);

        assertThat(first).as("keyedOperationReport должна вернуть Map с ключами "
                + "executed / replayed / stock / result / recordCountByKey").isNotNull();
        assertThat(first.get("executed")).as("первый вызов — операция выполнена").isEqualTo(true);
        assertThat(first.get("replayed")).as("первый вызов — это не replay").isEqualTo(false);
        assertThat(asLong(first.get("stock"))).as("100 - 7 = 93").isEqualTo(93L);
        assertThat(first.get("result"))
                .as("результат сохранён как строка (формат — на выбор сервиса)")
                .isInstanceOf(String.class);
        String firstResult = (String) first.get("result");
        assertThat(asLong(first.get("recordCountByKey")))
                .as("по ключу в таблице ровно одна запись").isEqualTo(1L);

        Map<String, Object> second = TaskTestSupport.invoke(requireService(),
                "keyedOperationReport",
                new Class<?>[]{String.class, Long.class, int.class},
                key, id, 7);

        assertThat(second.get("executed"))
                .as("повтор с тем же ключом — операция НЕ выполняется").isEqualTo(false);
        assertThat(second.get("replayed")).as("повтор — это replay").isEqualTo(true);
        assertThat(asLong(second.get("stock")))
                .as("списание не повторилось: 93, а не 86").isEqualTo(93L);
        assertThat(second.get("result"))
                .as("replay возвращает тот же результат, что первый вызов")
                .isEqualTo(firstResult);
        assertThat(asLong(second.get("recordCountByKey")))
                .as("вторая запись по ключу НЕ создаётся").isEqualTo(1L);

        // Контроль состояния БД мимо JPA:
        assertThat(jdbc.queryForObject("select stock_quantity from products where id = ?",
                Integer.class, id)).as("stock = 93 (одно списание)").isEqualTo(93);
        assertThat(jdbc.queryForObject(
                "select count(*) from idempotency_records where op_key = ?",
                Long.class, key)).as("одна запись по ключу").isEqualTo(1L);
    }
}
