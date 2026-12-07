package com.example.jpalab.tasks.t36;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.dto.ProductItemsSyncResult;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import com.example.jpalab.repository.ProductItemRepository;
import com.example.jpalab.repository.ProductRepository;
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
 * Тема 36, задание 08. Порядок — часть доменной модели: входной
 * список DTO определяет порядок элементов, сервис закрепляет его в
 * колонке position (0-based, для всех оставшихся элементов продукта,
 * без null). Проверка через два вызова: (1) перестановка
 * существующих элементов — порядок в БД (ORDER BY position) совпал
 * с порядком ввода; (2) новый порядок с новым элементом — обновлённые
 * строки сохранили id, удалённый исчез, position выровнены заново
 * (0..n-1).
 *
 * Контракт: synchronizeItems (см. README темы 36).
 *
 * Тест НЕ транзакционный: порядок — native-SELECT с ORDER BY
 * position. До реализации красный (бина нет либо position не
 * выставляется/не обновляется).
 */
@SpringBootTest
class TASK08Test {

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

    private List<Long> idsOf(Long productId) {
        return jdbc.queryForList("select id from product_items where product_id = ? "
                + "order by id", Long.class, productId);
    }

    private List<String> namesByPosition(Long productId) {
        return jdbc.queryForList(
                "select name from product_items where product_id = ? "
                        + "and position is not null order by position",
                String.class, productId);
    }

    private int nullPositions(Long productId) {
        return jdbc.queryForObject(
                "select count(*) from product_items where product_id = ? and position is null",
                Integer.class, productId);
    }

    @Test
    void orderPreservedByPosition() {
        Long p1 = saveProduct("T36-08-P1");
        Long a = saveItem(p1, "A");
        Long b = saveItem(p1, "B");
        Long c = saveItem(p1, "C");

        // 1) перестановка существующих: B, C, A
        TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of(
                        new ProductItemDto(b, "B2"),
                        new ProductItemDto(c, "C2"),
                        new ProductItemDto(a, "A2")));

        assertThat(namesByPosition(p1))
                .as("порядок в БД совпал с порядком входного списка").containsExactly("B2", "C2", "A2");
        assertThat(nullPositions(p1))
                .as("position выставлена каждому элементу продукта").isZero();

        // 2) новый порядок с новым элементом: A3, D, C3 (B2 отсутствует — удаляется)
        TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of(
                        new ProductItemDto(a, "A3"),
                        new ProductItemDto(null, "D"),
                        new ProductItemDto(c, "C3")));

        assertThat(namesByPosition(p1))
                .as("position пересчитана под новый порядок, B2 удалена")
                .containsExactly("A3", "D", "C3");
        assertThat(nullPositions(p1)).isZero();
        assertThat(idsOf(p1))
                .as("обновлённые строки не пересозданы; B2 исчезла")
                .contains(a, c)
                .doesNotContain(b);
    }
}
