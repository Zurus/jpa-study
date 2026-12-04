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
 * Тема 30, задание 04. Изменение УПРАВЛЯЕМОЙ копии ПОСЛЕ merge —
 * обычное «грязное» изменение: dirty checking при commit дописывает
 * его одним UPDATE, в БД — новое имя. merge без предварительных
 * изменений сам UPDATE не генерирует (строка загружается — SELECT).
 *
 * Контракт задания: метод
 *   String changeToCopyAfterMergeIsPersisted(Long productId, String finalName)
 * — tx1: em.find (detached, без изменений); tx2: m = em.merge(p);
 * m.setName(finalName); commit; вернуть m.getName().
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK04Test {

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
    void changeToManagedCopyAfterMergeIsPersisted() {
        Long productId = seed("T30-04");
        String finalName = "T30-04-final";

        String r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "changeToCopyAfterMergeIsPersisted",
                    new Class<?>[]{Long.class, String.class}, productId, finalName);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r)
                .as("метод возвращает имя в копии после commit")
                .isEqualTo(finalName);
        assertThat(count(sql, " from products "))
                .as("загрузка в tx1 + загрузка merge — 2 SELECT")
                .isEqualTo(2);
        assertThat(count(sql, "update products"))
                .as("изменение копии после merge — ровно один UPDATE")
                .isEqualTo(1);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        assertThat(nameInDb)
                .as("изменение управляемой копии дописано в БД")
                .isEqualTo(finalName);
    }
}
