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
 * Тема 36, задание 06. Защита от чужого id: DTO с id элемента,
 * принадлежащего ДРУГОМУ Product, не применяется — чужая запись ни
 * обновляется, ни удаляется (FK и имя не меняются), DTO идёт в
 * счётчик ignored. Без проверки принадлежности входной id можно
 * «перезаписать» или «удалить» чужие данные — сервис обязан
 * проверять, что элемент принадлежит синхронизируемому Product.
 *
 * Контракт: synchronizeItems (см. README темы 36).
 *
 * Тест НЕ транзакционный: состояние БД (включая FK) — native-SELECT.
 * До реализации красный (бина нет либо чужая запись изменена).
 */
@SpringBootTest
class TASK06Test {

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
    void foreignIdIgnored() {
        Long p1 = saveProduct("T36-06-P1");
        Long p2 = saveProduct("T36-06-P2");
        Long a = saveItem(p1, "A");
        Long b = saveItem(p1, "B");
        Long x = saveItem(p2, "X");

        ProductItemsSyncResult r = TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of(
                        new ProductItemDto(a, "A2"),
                        new ProductItemDto(x, "HACK")));

        assertThat(r.ignored())
                .as("DTO с id чужого элемента не применён").isEqualTo(1);
        assertThat(r.updated()).isEqualTo(1);
        assertThat(r.deleted()).as("собственный элемент B отсутствует во входной коллекции").isEqualTo(1);
        assertThat(r.created()).isZero();

        assertThat(idsOf(p1)).as("у P1 осталась только своя строка A").containsExactly(a);
        assertThat(namesOf(p1)).containsExactly("A2");

        assertThat(idsOf(p2))
                .as("чужой элемент P2.X не удалён").containsExactly(x);
        assertThat(namesOf(p2))
                .as("чужой элемент P2.X не обновлён").containsExactly("X");
        Long fk = jdbc.queryForObject(
                "select product_id from product_items where id = ?", Long.class, x);
        assertThat(fk).as("FK чужого элемента не изменён").isEqualTo(p2);
    }
}
