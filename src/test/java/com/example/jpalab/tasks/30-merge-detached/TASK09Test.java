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
 * Тема 30, задание 09. Spring Data save: решение «persist или merge»
 * по isNew(entity). Для detached-сущности с id — путь merge:
 * возвращена КОПИЯ (не переданный инстанс), 1 SELECT + 1 UPDATE.
 * Для новой сущности — путь persist: возвращён тот же инстанс,
 * 1 INSERT, 0 SELECT.
 *
 * Контракт задания: метод
 *   Map<String, Object> saveDetachedRoutesToMerge(Long productId, String newName)
 * — см. tasks/30-merge-detached/TASK-09.md (шаги a-b и ключи карты).
 *
 * Тест НЕ транзакционный: транзакции репозитория открывает Spring
 * (методы save транзакционные); подсчёт SQL — SqlCapture; состояние
 * БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK09Test {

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
    void saveRoutesDetachedToMergeAndNewToPersist() {
        Long productId = seed("T30-09");
        String newName = "T30-09-saved";

        Map<String, Object> r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "saveDetachedRoutesToMerge",
                    new Class<?>[]{Long.class, String.class}, productId, newName);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает карту-отчёт").isNotNull();
        assertThat(r.get("detachedReturnedNotSame"))
                .as("save для сущности с id — путь merge: возвращена копия")
                .isEqualTo(true);
        assertThat(r.get("detachedSelects")).as("путь merge — 1 SELECT").isEqualTo(1L);
        assertThat(r.get("detachedUpdates"))
                .as("изменённое состояние — 1 UPDATE")
                .isEqualTo(1L);
        assertThat(r.get("newReturnedSame"))
                .as("save для новой сущности — путь persist: тот же инстанс")
                .isEqualTo(true);
        assertThat(r.get("newInserts")).as("путь persist — 1 INSERT").isEqualTo(1L);
        assertThat(r.get("newSelects")).as("путь persist — 0 SELECT").isEqualTo(0L);

        assertThat(count(sql, " from products "))
                .as("итого за вызов: find в tx1 + save(detached) — 2 SELECT")
                .isEqualTo(2);
        assertThat(count(sql, "update products")).as("ровно 1 UPDATE").isEqualTo(1);
        assertThat(count(sql, "insert into products")).as("ровно 1 INSERT").isEqualTo(1);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        Long rowCount = tx.execute(status -> (Long) em.createNativeQuery(
                "select count(*) from products").getSingleResult());
        assertThat(nameInDb).as("имя обновлено через merge-путь save").isEqualTo(newName);
        assertThat(rowCount).as("seed + один новый товар").isEqualTo(2L);
    }
}
