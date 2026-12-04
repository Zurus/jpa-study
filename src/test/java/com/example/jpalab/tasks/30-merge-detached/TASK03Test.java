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
 * Тема 30, задание 03. em.merge(detached): исходный объект после
 * merge остаётся detached (em.contains(p) == false) и «заморожен»
 * в значении на момент вызова merge: изменение КОПИИ после merge он
 * в памяти не видит (у оригинала mergeName, у копии copyEdit);
 * копия управляема и её изменение дописывается в БД одним UPDATE.
 *
 * Контракт задания: метод
 *   Object[] originalStaysDetachedAfterMerge(Long productId, String mergeName, String copyEdit)
 * — tx1: em.find (detached); p.setName(mergeName); tx2: m = em.merge(p);
 * m.setName(copyEdit); до commit — em.contains(p), em.contains(m);
 * commit; вернуть Object[]{originalIsNotManaged, copyIsManaged,
 * p.getName(), m.getName()}.
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK03Test {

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
    void originalObjectStaysDetachedAfterMerge() {
        Long productId = seed("T30-03");
        String mergeName = "T30-03-merged";
        String copyEdit = "T30-03-edit";

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "originalStaysDetachedAfterMerge",
                    new Class<?>[]{Long.class, String.class, String.class},
                    productId, mergeName, copyEdit);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт из 4 значений").hasSize(4);
        assertThat(r[0])
                .as("исходный объект после merge НЕ в контексте — "
                        + "merge отслеживает копию, а не оригинал")
                .isEqualTo(true);
        assertThat(r[1])
                .as("возвращённая копия в контексте — управляема")
                .isEqualTo(true);
        assertThat(r[2])
                .as("оригинал «заморожен» в значении на момент merge: "
                        + "изменение копии он не видит")
                .isEqualTo(mergeName);
        assertThat(r[3])
                .as("копия имеет изменение, сделанное после merge")
                .isEqualTo(copyEdit);
        assertThat(count(sql, " from products "))
                .as("загрузка в tx1 + загрузка merge — 2 SELECT")
                .isEqualTo(2);
        assertThat(count(sql, "update products"))
                .as("изменение копии дописано — ровно один UPDATE")
                .isEqualTo(1);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        assertThat(nameInDb)
                .as("в БД — изменение КОПИИ, а не значение оригинала")
                .isEqualTo(copyEdit);
    }
}
