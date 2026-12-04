package com.example.jpalab.tasks.t30;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 30, задание 08. persist vs merge: persist строгий — принимает
 * только новые сущности (id = null) и «оживляет» переданный инстанс
 * (1 INSERT, 0 SELECT); сущность с существующим id —
 * EntityExistsException. merge универсальный — новый инстанс: 1
 * INSERT, 0 SELECT, но возвращает ДРУГОЙ инстанс, id переданного
 * остаётся null; существующая строка: 1 SELECT, 0 UPDATE (состояние
 * не менялось), работает без исключений.
 *
 * Контракт задания: метод
 *   Map<String, Object> persistVsMergeContrast(Long existingProductId)
 * — см. tasks/30-merge-detached/TASK-08.md (шаги a-d и ключи карты).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK08Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationContext applicationContext;

    @PersistenceContext
    private EntityManager em;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> productRepository.deleteAll());
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("mergeService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'mergeService'. Создайте @Service "
                    + "com.example.jpalab.service.MergeService в src/main/java.", e);
        }
    }

    private Long seed(String name) {
        return tx.execute(status -> productRepository.save(Product.builder()
                .name(name)
                .price(BigDecimal.ONE)
                .stockQuantity(1)
                .build()).getId());
    }

    private static long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    void persistStrictVsMergeUniversal() {
        Long existingId = seed("T30-08");

        Map<String, Object> r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "persistVsMergeContrast",
                    new Class<?>[]{Long.class}, existingId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает карту-отчёт").isNotNull();
        assertThat(r.get("persistNewInputManaged"))
                .as("persist «оживляет» переданный инстанс — он в контексте")
                .isEqualTo(true);
        assertThat(r.get("persistNewInserts")).as("persist(new) — 1 INSERT").isEqualTo(1L);
        assertThat(r.get("persistNewSelects")).as("persist(new) — 0 SELECT").isEqualTo(0L);
        assertThat(r.get("mergeNewReturnedNotSame"))
                .as("merge(new) возвращает другой инстанс")
                .isEqualTo(true);
        assertThat(r.get("mergeNewInputIdNull"))
                .as("id переданного transient-инстанса после merge остаётся null")
                .isEqualTo(true);
        assertThat(r.get("persistExistingException"))
                .as("persist сущности с существующим id — EntityExistsException")
                .isEqualTo("EntityExistsException");
        assertThat(r.get("mergeExistingWorks"))
                .as("merge той же сущности — без исключений")
                .isEqualTo(true);
        assertThat(r.get("mergeExistingSelects"))
                .as("merge существующей строки — 1 SELECT")
                .isEqualTo(1L);
        assertThat(r.get("mergeExistingUpdates"))
                .as("состояние не менялось — 0 UPDATE")
                .isEqualTo(0L);

        assertThat(count(sql, " from products "))
                .as("итого за вызов: find в tx1 + merge(existing) — 2 SELECT")
                .isEqualTo(2);
        assertThat(count(sql, "insert into products"))
                .as("persist(new) + merge(new) — 2 INSERT")
                .isEqualTo(2);
        assertThat(count(sql, "update products")).as("UPDATE нет").isEqualTo(0);

        Long rowCount = tx.execute(status -> (Long) em.createNativeQuery(
                "select count(*) from products").getSingleResult());
        assertThat(rowCount)
                .as("в таблице seed + 2 новых товара")
                .isEqualTo(3L);
    }
}
