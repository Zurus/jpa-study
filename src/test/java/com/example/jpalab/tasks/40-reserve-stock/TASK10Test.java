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
 * Тема 40, задание 10 (10/10): капкан «блокировка без транзакции».
 * Студенческий метод: попытка 1 — блокирующая выборка БЕЗ
 * транзакционного контекста; стек отказывается ставить лок вне
 * транзакции (проверено экспериментально в этом стеке: на границе
 * Spring Data-репозитория — InvalidDataAccessApiUsageException,
 * cause — TransactionRequiredException; при EntityManager.find —
 * TransactionRequiredException). Остаток после неудачной попытки
 * неизменён. Попытка 2 — та же бронь, но в транзакции (задание 01) —
 * проходит.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'stockReserveService'.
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
    void lockWithoutTransactionIsRejected() {
        Long id = createProduct("T40-10-widget", "10.00", 5);

        Map<String, Object> r = TaskTestSupport.invoke(requireService(),
                "lockWithoutTxReport", new Class<?>[]{Long.class, int.class}, id, 2);

        assertThat(r).as("lockWithoutTxReport должна вернуть Map с ключами "
                + "lockAttemptFailed / exceptionName / stockAfter / "
                + "properReserveSucceeded / stockAfterProper").isNotNull();
        assertThat(r.get("lockAttemptFailed"))
                .as("лок вне транзакции отклонён стеком (исключение, а не auto-commit)")
                .isEqualTo(true);
        assertThat((String) r.get("exceptionName"))
                .as("факт стека (проверено экспериментально): на границе Spring Data — "
                        + "InvalidDataAccessApiUsageException, при EntityManager.find — "
                        + "TransactionRequiredException")
                .isIn("InvalidDataAccessApiUsageException", "TransactionRequiredException");
        assertThat(asLong(r.get("stockAfter")))
                .as("без транзакции «резервирование» не резервирует ничего — остаток 5")
                .isEqualTo(5L);
        assertThat(r.get("properReserveSucceeded"))
                .as("в транзакции та же операция проходит")
                .isEqualTo(true);
        assertThat(asLong(r.get("stockAfterProper"))).as("5 - 2 = 3").isEqualTo(3L);
        assertThat(dbStock(id)).as("в БД (native-SELECT) остаток 3").isEqualTo(3);
    }
}
