package com.example.jpalab.tasks.t36;

import com.example.jpalab.dto.ProductItemDto;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Тема 36, задание 07. Дубликаты: правило домена — среди НОВЫХ
 * элементов (DTO без id) имя не должно повторяться. Входной список
 * с двумя одинаковыми именами новых элементов отклоняется целиком
 * (IllegalArgumentException), транзакция откатывается: в БД нет
 * ни одного из «двойных» элементов, существующие записи не
 * изменены. Частичное сохранение недопустимо.
 *
 * Контракт: synchronizeItems (см. README темы 36).
 *
 * Тест НЕ транзакционный: состояние БД после отката — native-SELECT.
 * До реализации красный (бина нет либо дубликаты сохранены).
 */
@SpringBootTest
class TASK07Test {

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

    @Test
    void duplicateNewNamesRejected() {
        Long p1 = saveProduct("T36-07-P1");
        Long a = saveItem(p1, "A");

        assertThatThrownBy(() -> TaskTestSupport.invoke(requireService(),
                        "synchronizeItems", new Class<?>[]{Long.class, List.class},
                        p1, List.of(new ProductItemDto(null, "D"), new ProductItemDto(null, "D"))))
                .as("повторяющееся имя среди новых элементов — отклонение, а не частичное сохранение")
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(idsOf(p1))
                .as("транзакция откатилась: состояние БД не изменилось").containsExactly(a);
        assertThat(namesOf(p1))
                .as("двойных элементов D в БД нет").containsExactly("A");
    }
}
