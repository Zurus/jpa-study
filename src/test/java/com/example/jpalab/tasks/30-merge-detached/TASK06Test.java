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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 30, задание 06. merge выполняет SELECT, только если строки
 * нет в persistence context: в новом контексте — 1 SELECT; когда
 * строка уже загружена в ту же транзакцию (em.find), merge в тот же
 * управляемый инстанс копирует состояние БЕЗ дополнительного SELECT
 * (в tx3 всего 1 SELECT — сам find). Изменений состояний нет —
 * UPDATE/INSERT отсутствуют, БД не изменилась.
 *
 * Контракт задания: метод
 *   Object[] mergeExecutesSelectOnlyWhenRowNotInContext(Long productIdA, Long productIdB)
 * — tx1: em.find обоих (detached, без изменений); tx2: merge первого
 * (новый контекст) + подсчёт SELECT в tx2; tx3: em.find второго +
 * merge его копии (строка уже в контексте) + подсчёт SELECT в tx3;
 * вернуть Object[]{selectsWhenRowAbsent, selectsWhenRowPresent}.
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK06Test {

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
    void mergeSelectsOnlyWhenRowNotInContext() {
        Long idA = seed("T30-06-A");
        Long idB = seed("T30-06-B");

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "mergeExecutesSelectOnlyWhenRowNotInContext",
                    new Class<?>[]{Long.class, Long.class}, idA, idB);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает [selectsWhenRowAbsent, selectsWhenRowPresent]").hasSize(2);
        assertThat(r[0])
                .as("новый контекст: merge загрузил строку — ровно 1 SELECT")
                .isEqualTo(1L);
        assertThat(r[1])
                .as("строка уже в контексте (после find): merge "
                        + "дополнительного SELECT не выполняет — в tx3 всего 1")
                .isEqualTo(1L);
        assertThat(count(sql, " from products "))
                .as("итого за вызов: 2 find в tx1 + 1 merge-SELECT в tx2 "
                        + "+ 1 find в tx3")
                .isEqualTo(4);
        assertThat(count(sql, "update products")).as("состояния не менялись").isEqualTo(0);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);

        String nameA = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", idA).getSingleResult());
        String nameB = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", idB).getSingleResult());
        assertThat(nameA).as("товар A не изменился").isEqualTo("T30-06-A");
        assertThat(nameB).as("товар B не изменился").isEqualTo("T30-06-B");
    }
}
