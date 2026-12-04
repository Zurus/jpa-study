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
 * Тема 30, задание 07. Merge без изменений: строка загружается
 * (если её нет в контексте — SELECT), но UPDATE не вырабатывается —
 * скопированное состояние совпадает со снапшотом; `@Version` в БД не
 * подвигается, имя не меняется; merge при этом возвращает НОВЫЙ
 * инстанс (m != p).
 *
 * Контракт задания: метод
 *   Boolean mergeWithoutChangesReturnsNewCopy(Long productId)
 * — tx1: em.find (detached, без изменений); tx2: m = em.merge(p);
 * commit; вернуть m != p.
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT
 * (имя и version до и после).
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK07Test {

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
    void mergeWithoutChangesExecutesNoUpdate() {
        Long productId = seed("T30-07");
        Long versionBefore = tx.execute(status -> (Long) em.createNativeQuery(
                "select version from products where id = :id")
                .setParameter("id", productId).getSingleResult());

        Boolean r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "mergeWithoutChangesReturnsNewCopy",
                    new Class<?>[]{Long.class}, productId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r)
                .as("merge вернул инстанс, отличный от переданного")
                .isTrue();
        assertThat(count(sql, " from products "))
                .as("загрузка в tx1 + загрузка merge — 2 SELECT")
                .isEqualTo(2);
        assertThat(count(sql, "update products"))
                .as("«пустой» merge UPDATE не вырабатывает")
                .isEqualTo(0);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        Long versionAfter = tx.execute(status -> (Long) em.createNativeQuery(
                        "select version from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        assertThat(nameInDb).as("имя в БД не изменилось").isEqualTo("T30-07");
        assertThat(versionAfter)
                .as("merge без изменений не двигает @Version")
                .isEqualTo(versionBefore);
    }
}
