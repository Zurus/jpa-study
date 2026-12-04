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
 * Тема 30, задание 10. Ловушка: merge не «подключает» оригинал к
 * сессии — после merge он detached ровно как до. Изменение
 * ОРИГИНАЛА после merge (secondChange) молча теряется: в БД после
 * первого merge остаётся firstChange, в памяти объекты расходятся
 * (оригинал — secondChange, копия — firstChange). «Очевидное»
 * повторное em.merge(оригинал) не спасает: после первого merge
 * @Version у оригинала устарел (он «помнит» версию на момент
 * загрузки, а строка в БД уже сменилась), и merge при загрузке
 * строки бросает OptimisticLockException. Спасает изменение только
 * перезагрузка сущности (em.find) и повторное применение.
 * SQL за вызов: 5 SELECT (find в tx1, merge в tx2, чтение в отдельной
 * tx, SELECT провалившегося merge в tx3, find в tx4) и ровно 2 UPDATE
 * (merge в tx2 и спасение в tx4).
 *
 * Контракт задания: метод
 *   Map<String, Object> mergeThenChangeOriginalTrap(Long productId, String firstChange, String secondChange)
 * — см. tasks/30-merge-detached/TASK-10.md (пункты 2-3, ключи карты).
 *
 * Тест НЕ транзакционный: транзакции — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'mergeService' нет.
 */
@SpringBootTest
class TASK10Test {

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
    void mergeThenChangeOriginalLosesUpdateUntilReload() {
        Long productId = seed("T30-10");
        String firstChange = "T30-10-first";
        String secondChange = "T30-10-second";

        Map<String, Object> r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "mergeThenChangeOriginalTrap",
                    new Class<?>[]{Long.class, String.class, String.class},
                    productId, firstChange, secondChange);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает карту-отчёт").isNotNull();
        assertThat(r.get("dbAfterFirstMerge"))
                .as("после первого merge в БД — firstChange: изменение "
                        + "оригинала после merge (secondChange) молча потеряно")
                .isEqualTo(firstChange);
        assertThat(r.get("originalInMemory"))
                .as("в памяти у оригинала — «потерянное» изменение")
                .isEqualTo(secondChange);
        assertThat(r.get("copyName"))
                .as("у копии — значение на момент merge (объекты разошлись)")
                .isEqualTo(firstChange);
        assertThat(r.get("secondMergeException"))
                .as("повторный merge оригинала не спасает: @Version у "
                        + "оригинала устарел — OptimisticLockException")
                .isEqualTo("OptimisticLockException");
        assertThat(r.get("rescueSucceeded"))
                .as("спасение через em.find + повторное применение — успешно")
                .isEqualTo(true);

        assertThat(count(sql, " from products "))
                .as("5 SELECT: find в tx1, merge в tx2, чтение в отдельной "
                        + "tx, SELECT провалившегося merge в tx3, find в tx4")
                .isEqualTo(5);
        assertThat(count(sql, "update products"))
                .as("ровно 2 UPDATE: merge в tx2 и спасение в tx4 "
                        + "(провалившийся merge UPDATE не выполнял)")
                .isEqualTo(2);
        assertThat(count(sql, "insert into products")).as("INSERT нет").isEqualTo(0);

        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from products where id = :id")
                .setParameter("id", productId).getSingleResult());
        assertThat(nameInDb)
                .as("после спасения в БД — secondChange")
                .isEqualTo(secondChange);
    }
}
