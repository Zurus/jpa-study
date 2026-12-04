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
 * Тема 30, задание 02. em.merge(detached): сессия НЕ «оживляет»
 * переданный объект — она копирует его состояние в управляемый
 * инстанс (строки нет в контексте — merge выполняет один SELECT по
 * таблице products) и возвращает ЭТОТ инстанс: m != p,
 * em.contains(m) == true (до commit), id сохраняется; изменённое
 * состояние дописывается одним UPDATE; в БД — новое имя.
 *
 * Контракт задания: метод
 *   Object[] mergeReturnsManagedCopy(Long productId, String newName)
 * — tx1: em.find (detached); p.setName(newName); tx2: m = em.merge(p),
 * до commit — em.contains(m); commit; вернуть Object[]{m != p,
 * copyIsManaged, m.getId()}.
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK02Test {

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
    void mergeReturnsManagedCopyDifferentFromOriginal() {
        Long productId = seed("T30-02");
        String newName = "T30-02-merged";

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "mergeReturnsManagedCopy",
                    new Class<?>[]{Long.class, String.class}, productId, newName);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r)
                .as("метод возвращает отчёт [copyIsNotSame, copyIsManaged, copyId]")
                .hasSize(3);
        assertThat(r[0])
                .as("merge вернул ДРУГОЙ инстанс, не тот, что передали")
                .isEqualTo(true);
        assertThat(r[1])
                .as("результат merge управляем (em.contains == true до commit)")
                .isEqualTo(true);
        assertThat(r[2])
                .as("id копии — идентификатор товара")
                .isEqualTo(productId);
        assertThat(count(sql, " from products "))
                .as("строки не было в контексте — merge выполнил ровно "
                        + "один SELECT (плюс загрузка в tx1 — итого 2)")
                .isEqualTo(2);
        assertThat(count(sql, "update products"))
                .as("состояние изменилось — ровно один UPDATE")
                .isEqualTo(1);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        assertThat(nameInDb).as("смерженное состояние дописано в БД").isEqualTo(newName);
    }
}
