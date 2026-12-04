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
 * Тема 30, задание 01. Detached-сущность: изменение поля вне
 * контекста (без merge) ни в одной сессии не существует — новая
 * транзакция не знает об инстансе (em.contains == false), UPDATE не
 * вырабатывается, в БД остаётся старое имя. В перехваченном SQL
 * вокруг вызова — только один SELECT (загрузка в tx1);
 * em.contains SQL не выполняет.
 *
 * Контракт задания (см. tasks/30-merge-detached/README.md): сервис
 * com.example.jpalab.service.MergeService (бин 'mergeService'), метод
 *   Object[] detachedChangeIsNotSavedWithoutMerge(Long productId, String newName)
 * — tx1: em.find (после commit инстанс detached); p.setName(newName)
 * без merge; tx2: em.contains(p); вернуть Object[]{p.getName(),
 * trackedByNewContext}.
 *
 * Тест НЕ транзакционный: сценарные транзакции — внутри метода
 * студента; подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK01Test {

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
    void detachedFieldChangeIsNotSavedWithoutMerge() {
        Long productId = seed("T30-01");
        String newName = "T30-01-changed";

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "detachedChangeIsNotSavedWithoutMerge",
                    new Class<?>[]{Long.class, String.class}, productId, newName);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт [inMemoryName, trackedByNewContext]").hasSize(2);
        assertThat(r[0])
                .as("изменение существует в памяти — сеттер сработал")
                .isEqualTo(newName);
        assertThat(r[1])
                .as("новая сессия не отслеживает detached-инстанс: "
                        + "em.contains == false")
                .isEqualTo(false);
        assertThat(count(sql, " from products "))
                .as("во всём вызове — только SELECT загрузки в tx1")
                .isEqualTo(1);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);
        assertThat(count(sql, "update products")).as("UPDATE нет").isEqualTo(0);
        assertThat(count(sql, "delete from products")).as("DELETE нет").isEqualTo(0);
        assertThat(sql.size())
                .as("em.contains SQL не выполняет — в перехваченном SQL "
                        + "ровно одно выражение")
                .isEqualTo(1);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        assertThat(nameInDb)
                .as("изменение detached-инстанса без merge в БД не попало")
                .isEqualTo("T30-01");
    }
}
