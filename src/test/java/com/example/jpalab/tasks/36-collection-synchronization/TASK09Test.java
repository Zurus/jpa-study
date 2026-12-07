package com.example.jpalab.tasks.t36;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import com.example.jpalab.repository.ProductItemRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 36, задание 09. Detached Product и merge: типичная ошибка
 * синхронизации — загрузить Product, после закрытия транзакции
 * «поправить» его коллекцию items в памяти и ожидать, что изменение
 * сохранится. Hibernate следит только за УПРАВЛЯЕМЫМИ инстансами:
 * добавление элемента в коллекцию detached-продукта не выполняет
 * НИ ОДНОГО DML — в памяти размер растёт, в БД изменений нет.
 * Правильный путь темы — synchronizeItems: управляемый Product
 * внутри транзакции (это и проверяет вторая фаза теста: тот же
 * замысел, проведённый через сервис, сохраняется).
 *
 * Контракт задания: метод сервиса
 *   Object[] detachedItemsModification(Long productId, List&lt;ProductItemDto&gt; intendedItems)
 * — tx1: загрузить Product (инициализировав коллекцию items) и
 * закрыть транзакцию (продукт detached); вне сессии добавить в его
 * коллекцию новые элементы из intendedItems (DTO без id) — без merge
 * и без открытой сессии; tx2: нейтивно посчитать элементы продукта
 * в БД. Вернуть Object[]{inMemorySize, dbCount}.
 *
 * Тест НЕ транзакционный: сценарные транзакции — внутри метода
 * студента; SQL — SqlCapture; состояние БД — native-SELECT. До
 * реализации красный: бина 'productItemsSyncService' нет.
 */
@SpringBootTest
class TASK09Test {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductItemRepository productItemRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from product_items where product_id in "
                + "(select id from products where name like 'T36-%')");
        jdbc.execute("delete from products where name like 'T36-%'");
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("productItemsSyncService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'productItemsSyncService'. Создайте @Service "
                    + "com.example.jpalab.service.ProductItemsSyncService в src/main/java "
                    + "(контракт — README темы 36).", e);
        }
    }

    private Long saveProduct(String name) {
        return productRepository.save(Product.builder()
                .name(name).price(BigDecimal.ONE).stockQuantity(1).build()).getId();
    }

    private Long saveItem(Long productId, String name) {
        return productItemRepository.save(ProductItem.builder()
                .name(name)
                .product(productRepository.findById(productId).orElseThrow())
                .build()).getId();
    }

    private List<String> namesOf(Long productId) {
        return jdbc.queryForList("select name from product_items where product_id = ? "
                + "order by id", String.class, productId);
    }

    private List<Long> idsOf(Long productId) {
        return jdbc.queryForList("select id from product_items where product_id = ? "
                + "order by id", Long.class, productId);
    }

    private static long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    void detachedItemsNotSavedWithoutMerge() {
        Long p1 = saveProduct("T36-09-P1");
        Long a = saveItem(p1, "A");

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "detachedItemsModification", new Class<?>[]{Long.class, List.class},
                    p1, List.of(new ProductItemDto(null, "B-detached")));
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("отчёт [inMemorySize, dbCount]").hasSize(2);
        assertThat(r[0])
                .as("в памяти detached-коллекция «приняла» добавленный элемент")
                .isEqualTo(2);
        assertThat(r[1])
                .as("БД не знает о изменении detached-коллекции (merge не было)")
                .isEqualTo(1);
        assertThat(namesOf(p1)).as("в БД по-прежнему только A").containsExactly("A");
        assertThat(count(sql, "insert into product_items"))
                .as("добавление в detached-коллекцию DML не выполняет: " + sql).isZero();
        assertThat(count(sql, "update product_items")).isZero();
        assertThat(count(sql, "delete from product_items")).isZero();

        // Правильный путь темы: тот же замысел — через synchronizeItems
        // на управляемом Product внутри транзакции.
        TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of(
                        new ProductItemDto(a, "A"),
                        new ProductItemDto(null, "B-detached")));

        assertThat(namesOf(p1))
                .as("через управляемый Product изменение сохранилось")
                .containsExactlyInAnyOrder("A", "B-detached");
        assertThat(idsOf(p1)).as("строка A не пересоздана").contains(a);
    }
}
