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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 40, задание 08 (8/10): резервирование нескольких товаров —
 * «всё или ничего». Одна транзакция: блокирующая выборка (в порядке
 * списка) и проверка у каждого товара; при первом «не хватает» —
 * откат ВСЕХ вычетов, сделанных в этой попытке. При успехе — вычет у
 * каждого и коммит. stocksAfter — свежее чтение итоговых остатков.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
 */
@SpringBootTest
class TASK08Test {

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

    @SuppressWarnings("unchecked")
    private static Map<Long, Long> stocksOf(Map<String, Object> report) {
        return (Map<Long, Long>) report.get("stocksAfter");
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void multiReserveIsAllOrNothing() {
        Long a = createProduct("T40-08-a", "10.00", 10);
        Long b = createProduct("T40-08-b", "10.00", 2);

        // Фаза 1: по 3 у каждого — у B не хватает (2 < 3): вся операция
        // откатывается, включая уже сделанный в попытке вычет у A.
        Map<String, Object> r1 = TaskTestSupport.invoke(requireService(),
                "multiReserveReport", new Class<?>[]{List.class, int.class},
                List.of(a, b), 3);

        assertThat(r1).as("multiReserveReport должна вернуть Map с ключами "
                + "reserved / insufficientId / stocksAfter").isNotNull();
        assertThat(r1.get("reserved")).as("у B остаток 2 < 3 — резерв отклонён").isEqualTo(false);
        assertThat(asLong(r1.get("insufficientId"))).as("не хватило у B").isEqualTo(b);
        Map<Long, Long> stocks1 = stocksOf(r1);
        assertThat(stocks1).as("stocksAfter — Map<Long, Long> по id товаров").isNotNull();
        assertThat(asLong(stocks1.get(a)))
                .as("вычет у A (10 -> 7) откатился вместе с отказом по B").isEqualTo(10L);
        assertThat(asLong(stocks1.get(b))).isEqualTo(2L);
        assertThat(dbStock(a)).as("в БД (native-SELECT) A = 10").isEqualTo(10);
        assertThat(dbStock(b)).as("в БД (native-SELECT) B = 2").isEqualTo(2);

        // Фаза 2: по 1 у каждого — хватает у всех.
        Map<String, Object> r2 = TaskTestSupport.invoke(requireService(),
                "multiReserveReport", new Class<?>[]{List.class, int.class},
                List.of(a, b), 1);

        assertThat(r2.get("reserved")).as("хватает у обоих — резерв выполнен").isEqualTo(true);
        assertThat(r2.get("insufficientId")).as("при успехе insufficientId = null").isNull();
        Map<Long, Long> stocks2 = stocksOf(r2);
        assertThat(asLong(stocks2.get(a))).as("10 - 1 = 9").isEqualTo(9L);
        assertThat(asLong(stocks2.get(b))).as("2 - 1 = 1").isEqualTo(1L);
        assertThat(dbStock(a)).as("в БД (native-SELECT) A = 9").isEqualTo(9);
        assertThat(dbStock(b)).as("в БД (native-SELECT) B = 1").isEqualTo(1);
    }
}
