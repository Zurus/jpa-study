package com.example.jpalab.tasks.t40;

import com.example.jpalab.entity.Product;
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

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 40, задание 06 (6/10): таймаут блокировки — поведение операции.
 * Тест держит строку «сырым» JDBC (UPDATE без commit, 4 c); студенческий
 * метод делает ОДНУ блокирующую попытку, которая обрывается таймаутом
 * H2 (~2 c, DEFAULT_LOCK_TIMEOUT, проверено экспериментально: на
 * границе Spring — JpaSystemException, причина — Connection is closed),
 * перехватывает исключение на границе попытки и возвращает отчёт, не
 * дожидаясь освобождения строки. После коммита держателя повтор через
 * кумулятивную reserveReport (задание 01) проходит.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
 */
@SpringBootTest
class TASK06Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private DataSource dataSource;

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

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("тест прерван", e);
        }
    }

    @Test
    void reserveTimesOutAndSucceedsAfterRelease() throws Exception {
        Long id = createProduct("T40-06-widget", "10.00", 5);

        // Держатель строки: «сырой» JDBC, UPDATE без commit на 4 секунды.
        CountDownLatch holding = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            try (Connection c = dataSource.getConnection()) {
                c.setAutoCommit(false);
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("update products set stock_quantity = stock_quantity - 1 "
                            + "where id = " + id);
                }
                holding.countDown(); // строка держится, коммита ещё нет
                sleep(4000);
                c.commit();
            } catch (Exception e) {
                throw new RuntimeException("не удалось держать строку", e);
            }
        });
        holder.start();
        assertThat(holding.await(10, TimeUnit.SECONDS))
                .as("держатель должен успеть заблокировать строку").isTrue();

        SqlCapture.start();
        long t0 = System.currentTimeMillis();
        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "timeoutReserveReport", new Class<?>[]{Long.class, int.class}, id, 2);
        long elapsed = System.currentTimeMillis() - t0;
        List<String> sql;
        try {
            sql = SqlCapture.statements();
        } finally {
            SqlCapture.stop();
        }
        holder.join(10_000);

        assertThat(r).as("timeoutReserveReport должна вернуть Map с ключами "
                + "timedOut / exceptionName / stockAfter").isNotNull();
        assertThat(r.get("timedOut"))
                .as("H2 DEFAULT_LOCK_TIMEOUT (~2 c) — попытка не дождалась 4-секундного холдера")
                .isEqualTo(true);
        assertThat((String) r.get("exceptionName"))
                .as("факт стека (проверено экспериментально): на границе "
                        + "TransactionTemplate — JpaSystemException")
                .isEqualTo("JpaSystemException");
        assertThat(elapsed)
                .as("операция завершилась по таймауту (~2 c), а не после 4 c холдера: "
                        + elapsed + " мс")
                .isBetween(1200L, 3600L);
        assertThat(sql)
                .as("попытка была именно блокирующей (SELECT ... for update); "
                        + "перехваченное SQL: " + sql)
                .anyMatch(s -> s.toLowerCase().contains("for update"));
        assertThat(asLong(r.get("stockAfter")))
                .as("попытка ничего не изменила — остаток 5 (коммит холдера ещё впереди)")
                .isEqualTo(5L);

        // После коммита холдера (остаток 4) повтор через задание 01 проходит:
        Map<String, Object> r2 = TaskTestSupport.invoke(requireService(),
                "reserveReport", new Class<?>[]{Long.class, int.class}, id, 2);
        assertThat(r2.get("reserved")).as("строка освобождена — бронь проходит").isEqualTo(true);
        assertThat(asLong(r2.get("stockAfter")))
                .as("5 - 1 (холдер) - 2 (резерв) = 2").isEqualTo(2L);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 2").isEqualTo(2);
    }
}
