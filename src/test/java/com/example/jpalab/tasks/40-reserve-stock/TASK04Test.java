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

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 40, задание 04 (4/10): PESSIMISTIC_WRITE в момент
 * резервирования — проверка ФОРМЫ запроса. Транзакция брони должна
 * читать строку блокирующей выборкой: Hibernate дописывает режим
 * блокировки в строку запроса (`... where p1_0.id=? for update`,
 * проверено экспериментально). Тест «вооружает» SqlCapture (тема 25)
 * на своём потоке — поэтому метод здесь выполняется в вызывающем
 * потоке (своих потоков в задании нет).
 *
 * Обычный findById + save в одном потоке вёл бы себя одинаково по
 * состоянию БД — различает его только форма SQL.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
 */
@SpringBootTest
class TASK04Test {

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
    void reserveUsesSelectForUpdate() {
        Long id = createProduct("T40-04-widget", "10.00", 5);

        SqlCapture.start();
        Map<String, Object> r;
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "reserveWriteFormReport", new Class<?>[]{Long.class, int.class}, id, 2);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("reserveWriteFormReport должна вернуть Map с ключами "
                + "reserved / stockAfter").isNotNull();
        assertThat(r.get("reserved")).as("остаток 5 >= 2 — бронь успешна").isEqualTo(true);
        assertThat(asLong(r.get("stockAfter"))).as("остаток после брони = 3").isEqualTo(3L);
        assertThat(sql)
                .as("в транзакции брони строка читается блокирующей выборкой "
                        + "(SELECT ... for update); перехваченное SQL: " + sql)
                .anyMatch(s -> s.toLowerCase().contains("for update"));
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 3").isEqualTo(3);
    }
}
