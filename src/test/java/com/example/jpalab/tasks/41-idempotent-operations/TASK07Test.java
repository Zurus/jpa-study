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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 41, задание 07 (7/10): идемпотентное удаление. Первое удаление
 * находит и стирает строку; повторное удаление того же ключа не падает
 * с исключением — «не нашёл» это чистый результат, строк с ключом ноль.
 *
 * Тест НЕ транзакционный. До реализации тест красный: в контексте нет
 * бина 'idempotentOperationsService'.
 */
@SpringBootTest
class TASK07Test {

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
        jdbc.update("delete from products where external_sku like 'T41-%'");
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

    private Long createProduct(String name, String sku, String price) {
        Product p = new Product();
        p.setName(name);
        p.setExternalSku(sku);
        p.setPrice(new BigDecimal(price));
        p.setStockQuantity(0);
        return tx.execute(s -> productRepository.save(p).getId());
    }

    private static long asLong(Object o) {
        return ((Number) o).longValue();
    }

    @Test
    void repeatDeleteIsCleanNoOp() {
        Long id = createProduct("T41-07-widget", "T41-07-sku", "10.00");
        Integer before = jdbc.queryForObject(
                "select count(*) from products where id = ?", Integer.class, id);
        assertThat(before).as("до удаления строка существует").isEqualTo(1);

        Object svc = requireService();
        Map<String, Object> r = TaskTestSupport.invoke(svc,
                "idempotentDeleteReport", new Class<?>[]{String.class}, "T41-07-sku");
        assertThat(r).as("idempotentDeleteReport возвращает Map с ключами "
                + "firstDeleted / secondNotFound / noException / skuRowCount").isNotNull();
        assertThat(r.get("firstDeleted"))
                .as("первое удаление находит и удаляет строку").isEqualTo(true);
        assertThat(r.get("secondNotFound"))
                .as("повторное удаление не находит строку и завершается чисто").isEqualTo(true);
        assertThat(r.get("noException"))
                .as("повторное удаление не выбросило исключение").isEqualTo(true);
        assertThat(asLong(r.get("skuRowCount")))
                .as("строк с ключом нет").isEqualTo(0L);

        Integer after = jdbc.queryForObject(
                "select count(*) from products where id = ?", Integer.class, id);
        assertThat(after).as("в БД строка стёрта").isEqualTo(0);
    }
}
