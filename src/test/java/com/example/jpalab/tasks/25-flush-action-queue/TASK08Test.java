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
 * Тема 25, задание 08. orphanRemoval = true: вынимание СУЩЕСТВУЮЩЕГО
 * (не нового) товара из инициализированной коллекции категории при
 * flush превращается в OrphanRemovalAction -> EntityDeleteAction:
 * Hibernate физически удаляет строку товара, а не обнуляет FK.
 * auxiliary-DELETE по элементным коллекциям товара идут ПЕРЕД
 * DELETE самой строки.
 *
 * Контракт задания: метод сервиса
 *   boolean removeProductFromCategory(Long categoryId, Long productId)
 * в одной транзакции: em.find категории (коллекция при этом
 * инициализируется), находит продукт в c.getProducts(), делает
 * remove. Возвращает true, если продукт найден и вынят.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
 */
@SpringBootTest
class TASK08Test {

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

    /** Сид: категория + 1 товар С ТЕГОМ. Возвращает [catId, pId]. */
    private Long[] seedTagged(String prefix) {
        return tx.execute(status -> {
            Category c = Category.builder().name(prefix + " CAT").build();
            Product p = Product.builder()
                    .name(prefix + " ORPHAN")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(c)
                    .build();
            p.getTags().add(prefix + "-tag");
            c.getProducts().add(p);
            categoryRepository.save(c);
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            ids.add(p.getId());
            return ids.toArray(new Long[0]);
        });
    }

    private int countById(Long productId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where id = :id").setParameter("id", productId)
                .getSingleResult()).intValue());
    }

    private int countCategoriesByName(String name) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from categories where name = :n").setParameter("n", name)
                .getSingleResult()).intValue());
    }

    private int countTagsOf(Long productId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from product_tags where product_id = :id")
                .setParameter("id", productId).getSingleResult()).intValue());
    }

    @Test
    void orphanIsDeletedWithAuxiliaryRowsFirst() {
        Long[] ids = seedTagged("T25-08");

        boolean[] rbox = new boolean[1];
        List<String> sql = capture(() -> rbox[0] = TaskTestSupport.invoke(requireService(),
                "removeProductFromCategory",
                new Class<?>[]{Long.class, Long.class},
                ids[0], ids[1]));
        boolean removed = rbox[0];

        assertThat(removed).as("метод возвращает true: товар вынят из коллекции");

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("orphanRemoval: вынутый «взрослый» товар удаляется физически "
                        + "(ровно один DELETE, EntityDeleteAction)\n" + sql)
                .isEqualTo(1);

        int aux = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.DELETE_PRODUCT_TAGS);
        int main = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.DELETE_PRODUCTS);
        assertThat(aux).as("auxiliary-DELETE по product_tags есть").isNotNegative();
        assertThat(aux)
                .as("auxiliary-DELETE по элементным коллекциям идёт ПЕРЕД "
                        + "DELETE строки товара")
                .isLessThan(main);

        assertThat(countById(ids[1])).as("строка товара удалена из БД").isZero();
        assertThat(countTagsOf(ids[1])).as("теги товара очищены").isZero();
        assertThat(countCategoriesByName("T25-08 CAT")).as("категория осталась").isEqualTo(1);
    }
}
