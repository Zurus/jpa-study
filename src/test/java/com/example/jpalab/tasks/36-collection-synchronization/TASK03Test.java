package com.example.jpalab.tasks.t36;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.dto.ProductItemsSyncResult;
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
 * Тема 36, задание 03. Элемент, которого НЕТ во входной коллекции,
 * должен быть удалён. Механизм — orphanRemoval: элемент остаётся
 * «вне» управляемой коллекции, и при flush Hibernate сам выдаёт
 * DELETE (без repository.deleteById и без em.remove). В перехваченном
 * SQL — ровно один DELETE по product_items (сирота) и ни одного
 * INSERT (остальные элементы не пересоздаются).
 *
 * Контракт: synchronizeItems (см. README темы 36).
 *
 * Тест НЕ транзакционный: SQL — SqlCapture; состояние БД —
 * native-SELECT. До реализации красный (бина нет либо сирота не
 * удаляется).
 */
@SpringBootTest
class TASK03Test {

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
    void removesMissingItem() {
        Long p1 = saveProduct("T36-03-P1");
        Long a = saveItem(p1, "A-old");
        Long b = saveItem(p1, "B");

        ProductItemsSyncResult r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "synchronizeItems", new Class<?>[]{Long.class, List.class},
                    p1, List.of(new ProductItemDto(a, "A-new")));
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r.deleted())
                .as("элемент B отсутствует во входной коллекции — удалён").isEqualTo(1);
        assertThat(r.updated()).isEqualTo(1);
        assertThat(r.created()).isZero();
        assertThat(r.ignored()).isZero();

        assertThat(namesOf(p1)).containsExactly("A-new");
        assertThat(idsOf(p1)).containsExactly(a);

        assertThat(count(sql, "delete from product_items"))
                .as("ровно один DELETE исчезнувшего элемента (orphan): " + sql).isEqualTo(1);
        assertThat(count(sql, "insert into product_items"))
                .as("ни одной пересозданной строки: " + sql).isZero();
    }
}
