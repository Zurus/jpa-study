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
 * Тема 36, задание 02. DTO с СУЩЕСТВУЮЩИМ id элемента данного Product —
 * «обновить»: сервис находит существующую запись по id и обновляет её
 * (name), НЕ пересоздавая строку: id остаётся тем же, дублей нет.
 *
 * Контракт (см. tasks/36-collection-synchronization/README.md): метод
 *   ProductItemsSyncResult synchronizeItems(Long productId, List&lt;ProductItemDto&gt; incomingItems)
 * — см. задание 01.
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения; состояние
 * БД — native-SELECT. До реализации красный (бина нет либо поведение
 * «создать ещё одну строку»).
 */
@SpringBootTest
class TASK02Test {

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
    void updatesExistingItem() {
        Long p1 = saveProduct("T36-02-P1");
        Long a = saveItem(p1, "A-old");

        ProductItemsSyncResult r = TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of(new ProductItemDto(a, "A-new")));

        assertThat(r.updated())
                .as("DTO с существующим id — обновлённый элемент").isEqualTo(1);
        assertThat(r.created()).as("новых элементов нет").isZero();
        assertThat(r.deleted()).isZero();
        assertThat(r.ignored()).isZero();

        assertThat(namesOf(p1)).as("имя обновлено").containsExactly("A-new");
        assertThat(idsOf(p1))
                .as("существующая строка обновлена, а не пересоздана (тот же id, без дублей)")
                .containsExactly(a);
    }
}
