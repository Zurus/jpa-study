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
 * Тема 29, задание 08. Обращение к СВОЙСТВУ неинициализированного
 * LAZY-прокси ПОСЛЕ окончания транзакции: сессия закрыта,
 * отложенный SELECT выполнять негде — Hibernate бросает
 * org.hibernate.LazyInitializationException. При этом: (а) SQL при
 * этом не выполняется (в перехваченном списке — только SELECT
 * загрузки товара); (б) само обращение к ПОЛЮ getCategory()
 * исключений не бросает — возвращается та же заглушка;
 * (в) прокси после неудачного доступа остаётся неинициализированным;
 * (г) БД не меняется.
 *
 * Контракт задания: метод сервиса
 *   Object[] proxyPropertyAccessAfterTransaction(Long productId)
 * — tx: em.find(productId) (к категории не обращаться); ПОСЛЕ
 * commit: p.getCategory().getName() (перехватить исключение —
 * simple name или "NO_EXCEPTION"), отдельно p.getCategory()
 * (исключение — simple name или null), флаг «прокси
 * неинициализирован»; вернуть {исключениеСвойства,
 * исключениеПоля, неинициализирован}.
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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
    void proxyPropertyAccessAfterTransactionThrowsLazyInitializationException() {
        Long[] ids = seed("T29-08 CAT", 1);
        Long categoryId = ids[0];
        Long productId = ids[1];

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "proxyPropertyAccessAfterTransaction", new Class<?>[]{Long.class}, productId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает отчёт").isNotNull();
        assertThat((String) r[0])
                .as("доступ к свойству неинициализированного прокси вне транзакции — "
                        + "LazyInitializationException (отложенный SELECT выполнять негде)")
                .isEqualTo("LazyInitializationException");
        assertThat(r[1])
                .as("обращение к ПОЛЮ getCategory() исключений не бросает — "
                        + "возвращается та же заглушка")
                .isNull();
        assertThat((Boolean) r[2])
                .as("неудачный доступ прокси не «инициализирует»: флаг остаётся "
                        + "«неинициализирован»")
                .isTrue();
        assertThat(selects(sql, "products"))
                .as("в сценарии — только SELECT загрузки товара")
                .isEqualTo(1);
        assertThat(selects(sql, "categories"))
                .as("LIE-доступ SELECT НЕ выполнил: по таблице categories — ноль")
                .isEqualTo(0);
        assertThat(sql.size())
                .as("во всём вызове — только SELECT загрузки")
                .isEqualTo(1);
        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from categories where id = :id")
                .setParameter("id", categoryId).getSingleResult());
        assertThat(nameInDb)
                .as("БД не изменилась: имя категории в БД то же")
                .isEqualTo("T29-08 CAT");
    }
}
