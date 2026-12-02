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
 * Тема 25, задание 05. Смешанный сценарий: одна транзакция содержит
 * persist новой категории, dirty-изменение товара и удаление другого
 * товара. При flush ActionQueue выполняет группы в фиксированном
 * порядке: INSERT (новые сущности) -> UPDATE (dirty) -> DELETE (удалённые).
 *
 * Контракт задания: метод сервиса
 *   void mixedActions(String newCategoryName, Long modifyProductId,
 *                     BigDecimal newPrice, Long removeProductId)
 * в одной транзакции: persist новой Category; em.find(modifyProductId)
 * и смена price; em.remove(em.find(removeProductId)).
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
 */
@SpringBootTest
class TASK05Test {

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

    /** Сид: категория + 2 товара. Возвращает [catId, keepId, removeId]. */
    private Long[] seedTwo(String prefix) {
        return tx.execute(status -> {
            Category c = Category.builder().name(prefix + " CAT").build();
            Product keep = Product.builder()
                    .name(prefix + " KEEP")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(c)
                    .build();
            Product remove = Product.builder()
                    .name(prefix + " GONE")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(c)
                    .build();
            c.getProducts().add(keep);
            c.getProducts().add(remove);
            categoryRepository.save(c);
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            ids.add(keep.getId());
            ids.add(remove.getId());
            return ids.toArray(new Long[0]);
        });
    }

    private int countCategoriesByName(String name) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from categories where name = :n").setParameter("n", name)
                .getSingleResult()).intValue());
    }

    private BigDecimal priceOf(Long productId) {
        return tx.execute(status -> (BigDecimal) em.createNativeQuery(
                "select price from products where id = :id").setParameter("id", productId)
                .getSingleResult());
    }

    private int countById(Long productId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where id = :id").setParameter("id", productId)
                .getSingleResult()).intValue());
    }

    @Test
    void mixedActionsRunInInsertUpdateDeleteOrder() {
        Long[] ids = seedTwo("T25-05");
        BigDecimal newPrice = new BigDecimal("77.77");

        List<String> sql = capture(() -> TaskTestSupport.invoke(requireService(),
                "mixedActions",
                new Class<?>[]{String.class, Long.class, BigDecimal.class, Long.class},
                "T25-05 NEWCAT", ids[1], newPrice, ids[2]));

        int ins = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.INSERT_CATEGORIES);
        int upd = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.UPDATE_PRODUCTS);
        int del = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.DELETE_PRODUCTS);
        assertThat(ins).as("INSERT новой категории есть в SQL-логе\n" + sql).isNotNegative();
        assertThat(upd).as("UPDATE изменённого товара есть в SQL-логе\n" + sql).isNotNegative();
        assertThat(del).as("DELETE удалённого товара есть в SQL-логе\n" + sql).isNotNegative();
        assertThat(ins)
                .as("порядок ActionQueue: INSERT до UPDATE")
                .isLessThan(upd);
        assertThat(upd)
                .as("порядок ActionQueue: UPDATE до DELETE")
                .isLessThan(del);

        assertThat(countCategoriesByName("T25-05 NEWCAT"))
                .as("новая категория зафиксирована")
                .isEqualTo(1);
        assertThat(priceOf(ids[1]))
                .as("цена изменённого товара обновлена")
                .isEqualByComparingTo(newPrice);
        assertThat(countById(ids[2]))
                .as("удалённый товар исчез из БД")
                .isZero();
    }
}
