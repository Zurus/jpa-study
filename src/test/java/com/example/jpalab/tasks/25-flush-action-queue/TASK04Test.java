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
 * Тема 25, задание 04. em.remove + flush: удаление managed-сущности
 * не пишет DELETE сразу — действие встаёт в ActionQueue (EntityDeleteAction)
 * и выполняется при flush: ровно один DELETE строки товара, при этом
 * auxiliary-DELETE по элементным коллекциям товара идут ПЕРЕД ним.
 *
 * Контракт задания: метод сервиса
 *   void deleteProductById(Long productId)
 * в одной транзакции находит Product (em.find) и удаляет em.remove.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
 */
@SpringBootTest
class TASK04Test {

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

    /** Сид: категория + 1 товар (без тегов). Возвращает [catId, pId]. */
    private Long[] seedOne(String prefix) {
        return tx.execute(status -> {
            Category c = Category.builder().name(prefix + " CAT").build();
            Product p = Product.builder()
                    .name(prefix + " P")
                    .price(BigDecimal.ONE)
                    .stockQuantity(1)
                    .category(c)
                    .build();
            c.getProducts().add(p);
            categoryRepository.save(c);
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            ids.add(p.getId());
            return ids.toArray(new Long[0]);
        });
    }

    private int countById(Long tableId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where id = :id").setParameter("id", tableId)
                .getSingleResult()).intValue());
    }

    private int countCategoriesByName(String name) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from categories where name = :n").setParameter("n", name)
                .getSingleResult()).intValue());
    }

    @Test
    void removeIssuesDeleteOnFlush() {
        Long[] ids = seedOne("T25-04");

        List<String> sql = capture(() -> TaskTestSupport.invoke(requireService(),
                "deleteProductById", new Class<?>[]{Long.class}, ids[1]));

        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.DELETE_PRODUCTS))
                .as("em.remove + flush даёт ровно ОДИН DELETE строки товара "
                        + "(EntityDeleteAction)\n" + sql)
                .isEqualTo(1);

        int aux = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.DELETE_PRODUCT_TAGS);
        int main = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.DELETE_PRODUCTS);
        assertThat(aux)
                .as("auxiliary-DELETE по product_tags выполняется")
                .isNotNegative();
        assertThat(aux)
                .as("очистка элементных коллекций товара (CollectionRecreateAction/Remove) "
                        + "идёт ПЕРЕД удалением самой строки")
                .isLessThan(main);

        assertThat(countById(ids[1]))
                .as("строка товара исчезла из БД")
                .isZero();
        assertThat(countCategoriesByName("T25-04 CAT"))
                .as("категория осталась")
                .isEqualTo(1);
    }
}
