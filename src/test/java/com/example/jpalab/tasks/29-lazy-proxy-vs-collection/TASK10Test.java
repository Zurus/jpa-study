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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 29, задание 10. Ловушка: судьба LAZY-прокси и LAZY-коллекции
 * после окончания транзакции — в одной транзакции загружены и товар,
 * и его категория (коллекция не тронута); после транзакции:
 * - прокси «спасён» загруженной целью: строка категории была
 *   загружена в ту же сессию, и прокси сопоставлен с загруженной
 *   инстанцией — p.getCategory().getName() и p.getCategory().getId()
 *   вне транзакции работают, без SQL и без исключений;
 * - коллекция «НЕ спасена»: она не использовалась ни разу —
 *   c.getProducts().size() вне транзакции —
 *   LazyInitializationException (загрузка родителя коллекцию не
 *   инициализирует);
 * - доступ к самому полю (getCategory() / getProducts()) в любом
 *   случае исключений не бросает;
 * - ни одно «ловушное» обращение SELECT не выполняет (в SQL — только
 *   две загрузки).
 * Контраст с заданиями 08/09: там категория НЕ загружалась, и
 * свойство прокси вне транзакции давало LIE; здесь цель в памяти —
 * и различие двух LAZY-механизмов видно целиком: ленивое состояние
 * ссылки стирается загрузкой целевой строки, а ленивое состояние
 * коллекции стирается только использованием самой коллекции.
 *
 * Контракт задания: метод сервиса
 *   Map<String, Object> lazyBehaviorTrapComparison(Long productId, Long categoryId)
 * — tx: em.find(productId) и em.find(categoryId) (к LAZY-связям не
 * обращаться); ПОСЛЕ commit, вне транзакции: выполнить «ловушные»
 * обращения и вернуть карту с ключами "proxyId" (Long id либо
 * simple name исключения), "proxyNameException" (String либо
 * null), "proxyFieldAccessException" (String либо null),
 * "collectionSizeException" (String либо null),
 * "collectionFieldAccessException" (String либо null).
 *
 * Тест НЕ транзакционный: транзакция — внутри метода студента;
 * подсчёт SQL — SqlCapture; состояние БД — native-SELECT.
 * До реализации тест красный: бина 'lazyLoadingService' нет.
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
    void detachedProxyIdWorksButPropertyAndCollectionUseThrow() {
        Long[] ids = seed("T29-10 CAT", 1);
        Long categoryId = ids[0];
        Long productId = ids[1];

        Map<String, Object> r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "lazyBehaviorTrapComparison",
                    new Class<?>[]{Long.class, Long.class}, productId, categoryId);
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("метод возвращает карту-отчёт").isNotNull();
        assertThat(r.get("proxyId"))
                .as("getId() вне транзакции работает: идентификатор категории "
                        + "совпадает с БД")
                .isEqualTo(categoryId);
        assertThat(r.get("proxyNameException"))
                .as("строка категории была загружена в той же сессии: прокси "
                        + "сопоставлен с загруженной инстанцией — доступ к имени "
                        + "вне транзакции РАБОТАЕТ (исключений нет, в отличие "
                        + "от задания 08, где цель не загружалась)")
                .isNull();
        assertThat(r.get("proxyFieldAccessException"))
                .as("получение ссылки полем getCategory() — без исключений")
                .isNull();
        assertThat(r.get("collectionSizeException"))
                .as("LAZY-коллекция ни разу не использовалась — size() вне "
                        + "транзакции: LazyInitializationException; загрузка "
                        + "родителя коллекцию не «спасает»")
                .isEqualTo("LazyInitializationException");
        assertThat(r.get("collectionFieldAccessException"))
                .as("получение обёртки полем getProducts() — без исключений")
                .isNull();
        assertThat(selects(sql, "products"))
                .as("в вызове — только SELECT загрузки товара")
                .isEqualTo(1);
        assertThat(selects(sql, "categories"))
                .as("в вызове — только SELECT загрузки категории")
                .isEqualTo(1);
        assertThat(sql.size())
                .as("ни одно «ловушное» обращение SELECT не выполнило")
                .isEqualTo(2);
        String nameInDb = tx.execute(status -> (String) em.createNativeQuery(
                        "select name from categories where id = :id")
                .setParameter("id", categoryId).getSingleResult());
        Long countInDb = tx.execute(status -> (Long) em.createNativeQuery(
                        "select count(*) from products where category_id = :id")
                .setParameter("id", categoryId).getSingleResult());
        assertThat(nameInDb).as("имя категории в БД не изменилось").isEqualTo("T29-10 CAT");
        assertThat(countInDb).as("число товаров категории в БД не изменилось").isEqualTo(1L);
    }
}
