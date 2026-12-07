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
 * Тема 36, задание 04. Полная синхронизация за ОДИН вызов: одна запись
 * обновляется (свой id, имя изменилось — строка не пересоздана), одна
 * удаляется (отсутствует во входной коллекции), одна создаётся (DTO
 * без id). Итоговое состояние БД и счётчики результата должны
 * совпасть: updated=1, deleted=1, created=1.
 *
 * Контракт: synchronizeItems (см. README темы 36).
 *
 * Тест НЕ транзакционный: состояние БД — native-SELECT. До
 * реализации красный (бина нет либо часть операций не выполнена).
 */
@SpringBootTest
class TASK04Test {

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
    void fullSync() {
        Long p1 = saveProduct("T36-04-P1");
        Long a = saveItem(p1, "A");
        Long b = saveItem(p1, "B");
        Long c = saveItem(p1, "C");

        ProductItemsSyncResult r = TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of(
                        new ProductItemDto(a, "A2"),
                        new ProductItemDto(c, "C2"),
                        new ProductItemDto(null, "D")));

        assertThat(r.created()).as("D — новый").isEqualTo(1);
        assertThat(r.updated()).as("A и C — обновлены").isEqualTo(2);
        assertThat(r.deleted()).as("B — отсутствует во входной коллекции").isEqualTo(1);
        assertThat(r.ignored()).isZero();

        assertThat(namesOf(p1)).containsExactlyInAnyOrder("A2", "C2", "D");
        assertThat(idsOf(p1))
                .as("обновлённые строки сохранили id; строка B удалена")
                .contains(a, c)
                .doesNotContain(b);
    }
}
