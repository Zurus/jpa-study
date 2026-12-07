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
 * Тема 36, задание 05. Пустая входная коллекция — «у товара больше нет
 * элементов»: ВСЕ существующие ProductItem данного Product удаляются
 * (orphanRemoval), счётчик deleted — полный. Элементы ДРУГИХ товаров
 * не затрагиваются: синхронизация идёт в пределах одного productId.
 *
 * Контракт: synchronizeItems (см. README темы 36).
 *
 * Тест НЕ транзакционный: состояние БД — native-SELECT. До реализации
 * красный (бина нет либо элементы не удалены).
 */
@SpringBootTest
class TASK05Test {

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

    private List<String> namesOf(Long productId) {
        return jdbc.queryForList("select name from product_items where product_id = ? "
                + "order by id", String.class, productId);
    }

    @Test
    void emptyCollectionRemovesAll() {
        Long p1 = saveProduct("T36-05-P1");
        Long p2 = saveProduct("T36-05-P2");
        saveItem(p1, "A");
        saveItem(p1, "B");
        Long x = saveItem(p2, "X");

        ProductItemsSyncResult r = TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of());

        assertThat(r.deleted())
                .as("пустая коллекция — все элементы продукта удалены").isEqualTo(2);
        assertThat(r.created()).isZero();
        assertThat(r.updated()).isZero();
        assertThat(r.ignored()).isZero();

        assertThat(idsOf(p1)).as("у продукта P1 элементов не осталось").isEmpty();
        assertThat(idsOf(p2)).as("чужой продукт P2 не затронут").containsExactly(x);
        assertThat(namesOf(p2)).containsExactly("X");
    }
}
