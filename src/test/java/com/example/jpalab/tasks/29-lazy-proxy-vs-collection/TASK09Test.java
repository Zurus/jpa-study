package com.example.jpalab.tasks.t29;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 29, задание 09. Использование неинициализированной
 * LAZY-коллекции ПОСЛЕ окончания транзакции: `size()` требует
 * отложенного SELECT строк коллекции, сессия закрыта — Hibernate
 * бросает org.hibernate.LazyInitializationException. При этом:
 * (а) SQL не выполняется (в перехваченном списке — только SELECT
 * загрузки категории); (б) само обращение к ПОЛЮ getProducts()
 * исключений не бросает — возвращается та же обёртка;
 * (в) wasInitialized() остаётся false (неудачная попытка
 * использования коллекцию не «загружает»); (г) БД не меняется.
 *
 * Контракт задания: метод сервиса
 *   Object[] collectionUseAfterTransaction(Long categoryId)
 * — tx: em.find(categoryId) (к коллекции не обращаться); ПОСЛЕ
 * commit: c.getProducts().size() (перехватить исключение — simple
 * name или "NO_EXCEPTION"), отдельно c.getProducts() (исключение —
 * simple name или null), wasInitialized() после транзакции;
 * вернуть {исключениеИспользования, исключениеПоля,
 * wasInitializedПослеТранзакции}.
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'lazyLoadingService' нет.
 */
@SpringBootTest
class TASK09Test {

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
            return applicationContext.getBean("lazyLoadingService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'lazyLoadingService'. Создайте @Service "
                    + "com.example.jpalab.service.LazyLoadingService в src/main/java.", e);
        }
    }

    /** Сид: категория + n товаров. Возвращает [catId, pId0, ...]. */
    private Long[] seed(String name, int n) {
        return tx.execute(status -> {
            Category c = Category.builder().name(name).build();
            for (int i = 0; i < n; i++) {
                Product p = Product.builder()
                        .name(name + " P" + i)
                        .price(BigDecimal.ONE)
                        .stockQuantity(1)
                        .category(c)
                        .build();
                c.getProducts().add(p);
            }
            categoryRepository.save(c); // cascade PERSIST детей
            List<Long> ids = new ArrayList<>();
            ids.add(c.getId());
            c.getProducts().forEach(p -> ids.add(p.getId()));
            return ids.toArray(new Long[0]);
        });
    }

    private static long selects(List<String> sql, String table) {
        return sql.stream()
                .filter(q -> q.toLowerCase().contains(" from " + table + " "))
                .count();
    }

    @Test
    void collectionUseAfterTransactionThrowsLazyInitializationException() {
        Long[] ids = seed("T29-09 CAT", 2);
        Long categoryId = ids[0];

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "collectionUseAfterTransaction", new Class<?>[]{Long.class}, categoryId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт").isNotNull();
        assertThat((String) r[0])
                .as("size() на неинициализированной коллекции вне транзакции — "
                        + "LazyInitializationException (отложенный SELECT строк "
                        + "коллекции выполнять негде)")
                .isEqualTo("LazyInitializationException");
        assertThat(r[1])
                .as("обращение к ПОЛЮ getProducts() исключений не бросает — "
                        + "возвращается та же обёртка")
                .isNull();
        assertThat((Boolean) r[2])
                .as("неудачная попытка использования коллекцию НЕ инициализирует: "
                        + "wasInitialized() после транзакции остаётся false")
                .isFalse();
        assertThat(selects(sql, "categories"))
                .as("в сценарии — только SELECT загрузки категории")
                .isEqualTo(1);
        assertThat(selects(sql, "products"))
                .as("LIE-доступ SELECT НЕ выполнил: по таблице products — ноль")
                .isEqualTo(0);
        assertThat(sql.size())
                .as("во всём вызове — только SELECT загрузки")
                .isEqualTo(1);
        Long countInDb = tx.execute(status -> (Long) em.createNativeQuery(
                        "select count(*) from products where category_id = :id")
                .setParameter("id", categoryId).getSingleResult());
        assertThat(countInDb)
                .as("БД не изменилась: у категории в БД те же 2 товара")
                .isEqualTo(2L);
    }
}
