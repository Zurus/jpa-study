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
 * Тема 30, задание 05. Изменение ОРИГИНАЛА ПОСЛЕ merge не
 * сохраняется: сессия отслеживает копию, а не тот объект, который
 * передали. В памяти объекты расходятся (оригинал — lostName, копия
 * — mergedName), в БД остаётся mergedName, исключений нет; «потерянное»
 * изменение UPDATE не сгенерировало (в SQL — только UPDATE самого
 * merge).
 *
 * Контракт задания: метод
 *   Object[] changeToOriginalAfterMergeIsNotPersisted(Long productId, String mergedName, String lostName)
 * — tx1: em.find (detached); p.setName(mergedName); tx2: m = em.merge(p);
 * p.setName(lostName) — изменение оригинала после merge; commit;
 * вернуть Object[]{p.getName(), m.getName()}.
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK05Test {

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
    void changeToOriginalAfterMergeIsNotPersisted() {
        Long productId = seed("T30-05");
        String mergedName = "T30-05-merged";
        String lostName = "T30-05-lost";

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "changeToOriginalAfterMergeIsNotPersisted",
                    new Class<?>[]{Long.class, String.class, String.class},
                    productId, mergedName, lostName);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает [originalNameInMemory, copyNameInMemory]").hasSize(2);
        assertThat(r[0])
                .as("в памяти оригинал имеет «потерянное» изменение")
                .isEqualTo(lostName);
        assertThat(r[1])
                .as("копия имеет смерженное значение")
                .isEqualTo(mergedName);
        assertThat(count(sql, " from products "))
                .as("загрузка в tx1 + загрузка merge — 2 SELECT")
                .isEqualTo(2);
        assertThat(count(sql, "update products"))
                .as("UPDATE только от merge с изменением до merge; "
                        + "изменение оригинала после merge его не сгенерировало")
                .isEqualTo(1);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        assertThat(nameInDb)
                .as("в БД — смерженное значение; lostName потеряно молча "
                        + "(без исключений)")
                .isEqualTo(mergedName);
    }
}
