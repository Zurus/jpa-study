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
 * Тема 40, задание 09 (9/10): конкурентное резервирование последней
 * единицы. Студенческий метод сам запускает 5 потоков, каждый в своей
 * транзакции брони PESSIMISTIC_WRITE; строковая блокировка
 * сериализует потоки, поэтому агрегат детерминирован: ровно один
 * победитель, остаток ровно 0, перепродажи нет.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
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
    void lastUnitRaceHasExactlyOneWinner() {
        Long id = createProduct("T40-09-widget", "10.00", 1);

        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "lastUnitRaceReport", new Class<?>[]{Long.class, int.class}, id, 5);

        assertThat(r).as("lastUnitRaceReport должна вернуть Map с ключами "
                + "winners / rejected / stockAfter / oversold").isNotNull();
        assertThat(asLong(r.get("winners")))
                .as("единственную единицу забирает ровно один из пяти потоков")
                .isEqualTo(1L);
        assertThat(asLong(r.get("rejected")))
                .as("после коммита победителя остальные видят 0 < 1 — отказ")
                .isEqualTo(4L);
        assertThat(asLong(r.get("stockAfter")))
                .as("остаток ровно 0 — перепродажи нет").isEqualTo(0L);
        assertThat(r.get("oversold")).as("остаток не стал отрицательным").isEqualTo(false);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 0").isZero();
    }
}
