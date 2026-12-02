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
 * Тема 25, задание 10. Ловушка + итог темы: удаление категории,
 * у которой есть товары. cascade = ALL + orphanRemoval = true на
 * Category.products — Hibernate должен удалить всех детей РАНЬШЕ
 * родителя (иначе FK products.category_id окажется висящей):
 * auxiliary-DELETE по коллекциям каждого товара, затем DELETE всех
 * товаров и ТОЛЬКО ПОТОМ DELETE категории.
 *
 * Контракт задания: метод сервиса
 *   void removeCategoryCascade(Long categoryId)
 * в одной транзакции: em.find(categoryId) + em.remove(category).
 * Больше ничего делать не нужно — очередь действий построена
 * cascade-конфигурацией сущностей.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
 */
@SpringBootTest
class TASK10Test {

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

    /** Сид: категория + 2 товара (у одного тег). Возвращает [catId, p1, p2]. */
    private Long[] seedCatWithTwo(String prefix) {
        return tx.execute(status -> {
            Category c = Category.builder().name(prefix + " CAT").build();
            Product p1 = Product.builder()
                    .name(prefix + " P1")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(c)
                    .build();
            p1.getTags().add(prefix + "-tag");
            Product p2 = Product.builder()
                    .name(prefix + " P2")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(c)
                    .build();
            c.getProducts().add(p1);
            c.getProducts().add(p2);
            categoryRepository.save(c);
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            ids.add(p1.getId());
            ids.add(p2.getId());
            return ids.toArray(new Long[0]);
        });
    }

    private int countCategoriesById(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from categories where id = :id").setParameter("id", catId)
                .getSingleResult()).intValue());
    }

    private int countProductsOf(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where category_id = :id")
                .setParameter("id", catId).getSingleResult()).intValue());
    }

    @Test
    void childrenDeletedBeforeParent() {
        Long[] ids = seedCatWithTwo("T25-10");

        List<String> sql = capture(() -> TaskTestSupport.invoke(requireService(),
                "removeCategoryCascade", new Class<?>[]{Long.class}, ids[0]));

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_CATEGORIES))
                .as("категория удалена одним DELETE\n" + sql)
                .isEqualTo(1);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("оба товара удалены (orphanRemoval по cascade-удаляемому родителю)\n" + sql)
                .isEqualTo(2);

        int delCat = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.DELETE_CATEGORIES);
        int lastDelProd = SqlOrderSupport.lastIndex(sql, SqlOrderSupport.DELETE_PRODUCTS);
        assertThat(delCat).isNotNegative();
        assertThat(lastDelProd).isNotNegative();
        assertThat(delCat)
                .as("ВСЕ DELETE товаров обязаны выполниться РАНЬШЕ DELETE категории, "
                        + "иначе FK products.category_id осталась бы висящей\n" + sql)
                .isGreaterThan(lastDelProd);

        assertThat(countCategoriesById(ids[0])).as("категории в БД больше нет").isZero();
        assertThat(countProductsOf(ids[0])).as("товаров категории в БД больше нет").isZero();
    }
}
