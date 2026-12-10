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
 * Тема 40, задание 05 (5/10): PESSIMISTIC_READ в момент
 * пред-резервной проверки. Студенческий метод сам разворачивает
 * детерминированный сценарий: писатель держит не-закоммиченный UPDATE
 * (остаток 5 -> 1, flush, 1500 мс до commit); блокирующее чтение
 * (PESSIMISTIC_READ) начинается после сигнала писателя «обновление
 * записано» и ждёт его коммита (PESSIMISTIC_READ в H2 — тот же
 * for update, тема 20/08), поэтому решение «хватает / не хватает»
 * строится на закоммиченном значении (1), а не на пред-коммитном
 * снапшоте (5).
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
 */
@SpringBootTest
class TASK05Test {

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
    void lockedReadDecidesOnCommittedValue() {
        Long id = createProduct("T40-05-widget", "10.00", 5);

        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "readLockDecisionReport", new Class<?>[]{Long.class, int.class}, id, 3);

        assertThat(r).as("readLockDecisionReport должна вернуть Map с ключами "
                + "stockAtLockedRead / sufficient / readElapsedMillis / "
                + "decisionOnCommittedValue").isNotNull();
        assertThat(asLong(r.get("stockAtLockedRead")))
                .as("блокирующее чтение дождалось коммита писателя: значение 1, "
                        + "а не пред-коммитный снапшот 5")
                .isEqualTo(1L);
        assertThat(r.get("sufficient"))
                .as("решение на закоммиченном значении: 1 < 3 — «не хватает»")
                .isEqualTo(false);
        assertThat(asLong(r.get("readElapsedMillis")))
                .as("блокирующее чтение ждало коммита писателя (~1500 мс): "
                        + "фактически " + r.get("readElapsedMillis") + " мс")
                .isBetween(800L, 5000L);
        assertThat(r.get("decisionOnCommittedValue"))
                .as("решение построено на закоммиченном значении")
                .isEqualTo(true);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 1").isEqualTo(1);
    }
}
