package com.example.jpalab.tasks.t25;

import com.example.jpalab.entity.Category;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 25, задание 03. persist + явный flush + запрос: flush прогоняет
 * очередь действий (в т.ч. EntityInsertAction), поэтому последующий
 * запрос в той же транзакции видит новую строку — в SQL-логе INSERT
 * товара предшествует SELECT (count) по таблице товаров.
 *
 * Контракт задания: метод сервиса
 *   int persistFlushAndCount(Long categoryId, String productName)
 * в одной транзакции: persist нового Product категории, em.flush(),
 * затем JPQL-счётчик товаров категории; возвращает счётчик.
 *
 * До реализации тест красный: бина 'actionQueueService' нет.
 */
@SpringBootTest
class TASK03Test {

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

    private Long seedEmptyCat(String name) {
        return tx.execute(status -> categoryRepository
                .save(Category.builder().name(name).build()).getId());
    }

    /** Нейтивное (мимо L1-кэша) число товаров категории. */
    private int countProducts(Long catId) {
        return tx.execute(status -> ((Number) em.createNativeQuery(
                "select count(*) from products where category_id = :id")
                .setParameter("id", catId).getSingleResult()).intValue());
    }

    @Test
    void flushMakesInsertVisibleToQuery() {
        Long catId = seedEmptyCat("T25-03 CAT");

        int[] nbox = new int[1];
        List<String> sql = capture(() -> nbox[0] = TaskTestSupport.invoke(requireService(),
                "persistFlushAndCount",
                new Class<?>[]{Long.class, String.class},
                catId, "T25-03 P"));
        int counted = nbox[0];

        assertThat(counted)
                .as("запрос ПОСЛЕ flush видит только что созданную строку")
                .isEqualTo(1);

        int ins = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.INSERT_PRODUCTS);
        int cnt = SqlOrderSupport.firstIndex(sql, SqlOrderSupport.SELECT_COUNT_PRODUCTS);
        assertThat(ins).as("INSERT товара есть в SQL-логе\n" + sql).isNotNegative();
        assertThat(cnt).as("COUNT-запрос есть в SQL-логе\n" + sql).isNotNegative();
        assertThat(ins)
                .as("INSERT (действие ActionQueue, выполненное на flush) обязан "
                        + "предшествовать COUNT-запросу той же транзакции")
                .isLessThan(cnt);
        assertThat(SqlOrderSupport.count(sql, SqlOrderSupport.INSERT_PRODUCTS))
                .as("ровно один INSERT товара").isEqualTo(1);

        assertThat(countProducts(catId))
                .as("в БД у категории 1 товар после commit")
                .isEqualTo(1);
    }
}
