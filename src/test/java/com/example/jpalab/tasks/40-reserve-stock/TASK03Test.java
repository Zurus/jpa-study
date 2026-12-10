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
 * Тема 40, задание 03 (3/10): два конкурентных запроса на один товар.
 * Студенческий метод сам запускает два потока (каждый в своей
 * транзакции брони PESSIMISTIC_WRITE); строковая блокировка
 * сериализует их, поэтому агрегат детерминирован: при остатке 5 и
 * запросах 3+3 ровно одна бронь успевает (остаток 2), вторая
 * отклоняется. Тест потоков не запускает — только читает итог.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
 */
@SpringBootTest
class TASK03Test {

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
    void concurrentReservesSerializeOnRowLock() {
        Long id = createProduct("T40-03-widget", "10.00", 5);

        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "concurrentReserveReport", new Class<?>[]{Long.class, int.class, int.class},
                id, 3, 3);

        assertThat(r).as("concurrentReserveReport должна вернуть Map с ключами "
                + "successCount / failureCount / stockAfter / oversold").isNotNull();
        assertThat(asLong(r.get("successCount")))
                .as("из 3+3 = 6 при остатке 5 успевает ровно одна бронь").isEqualTo(1L);
        assertThat(asLong(r.get("failureCount")))
                .as("вторая бронь видит остаток 2 < 3 — отказ").isEqualTo(1L);
        assertThat(asLong(r.get("stockAfter")))
                .as("остаток 5 - 3 = 2, перепродажи нет").isEqualTo(2L);
        assertThat(r.get("oversold")).as("остаток не стал отрицательным").isEqualTo(false);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 2").isEqualTo(2);
    }
}
