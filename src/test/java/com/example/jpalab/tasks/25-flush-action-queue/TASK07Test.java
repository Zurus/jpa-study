package com.example.jpalab.tasks.t25;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.SqlOrderSupport;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 25, задание 07. Перенос товара между категориями — это НЕ
 * delete + insert: для managed-сущности с изменённым @ManyToOne-полем
 * ActionQueue ставит ровно один EntityUpdateAction (UPDATE FK).
 *
 * Контракт задания: метод сервиса
 *   Long moveProductToCategory(Long productId, String toCategoryName)
 * в одной транзакции: em.find товара, em.find категории по имени;
 * выставляется p.setCategory(newCat); newCat.getProducts().add(p).
 * ВАЖНО: из старой коллекции товар НЕ вынимать (см. подсказку
 * в TASK-07.md) — при orphanRemoval = true вынимание «взрослого»
 * товара означает его удаление, а не перенос.
 * Возвращает id перенесённого товара.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
 */
@SpringBootTest
class TASK07Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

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
        tx.executeWithoutResult(status -> {
            productRepository.deleteAll();
            categoryRepository.deleteAll();
        });
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("actionQueueService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'actionQueueService'. Создайте @Service "
                    + "com.example.jpalab.service.ActionQueueService в src/main/java.", e);
        }
    }

    private List<String> capture(Runnable action) {
        SqlCapture.start();
        try {
            action.run();
        } finally {
            SqlCapture.stop();
        }
        return SqlCapture.statements();
    }

    /** Сид: FROM (1 товар) + TO (0 товаров). Возвращает [fromId, toId, pId]. */
    private Long[] seedFromTo(String prefix) {
        return tx.execute(status -> {
            Category from = Category.builder().name(prefix + " FROM").build();
            Category to = Category.builder().name(prefix + " TO").build();
            Product p = Product.builder()
                    .name(prefix + " MOVING")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(from)
                    .build();
            from.getProducts().add(p);
            categoryRepository.save(from);
            categoryRepository.save(to);
            List<Long> ids = new ArrayList<>();
            ids.add(from.getId());
            ids.add(to.getId());
            ids.add(p.getId());
            return ids.toArray(new Long[0]);
        });
    }

    private Long categoryOf(Long productId) {
        return tx.execute(status -> (Long) em.createNativeQuery(
                "select category_id from products where id = :id")
                .setParameter("id", productId).getSingleResult());
    }

    private int countProducts(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where category_id = :id")
                .setParameter("id", catId).getSingleResult()).intValue());
    }

    @Test
    void movedProductOnlyGetsFkUpdate() {
        Long[] ids = seedFromTo("T25-07");

        Long[] mbox = new Long[1];
        List<String> sql = capture(() -> mbox[0] = TaskTestSupport.invoke(requireService(),
                "moveProductToCategory",
                new Class<?>[]{Long.class, String.class},
                ids[2], "T25-07 TO"));
        Long movedId = mbox[0];

        assertThat(movedId).as("метод возвращает id перенесённого товара").isEqualTo(ids[2]);

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.UPDATE_PRODUCTS))
                .as("перенос = ровно один UPDATE (смена FK, EntityUpdateAction)\n" + sql)
                .isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("INSERT быть не должно").isZero();
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("DELETE быть не должно: перенос — это не удаление")
                .isZero();

        assertThat(categoryOf(ids[2]))
                .as("FK теперь указывает на новую категорию")
                .isEqualTo(ids[1]);
        assertThat(countProducts(ids[0])).as("в старой категории товаров нет").isZero();
        assertThat(countProducts(ids[1])).as("в новой категории 1 товар").isEqualTo(1);
    }
}
