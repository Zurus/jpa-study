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
 * Тема 36, задание 01. Вход в тему: синхронизация @OneToMany-коллекции
 * с входным DTO — первый случай. DTO БЕЗ id означает «новый элемент»:
 * сервис создаёт новую запись ProductItem и привязывает её к Product
 * (обратная ссылка item.setProduct(product) + добавление в управляемую
 * коллекцию). Существующие элементы при этом не трогаются: и не
 * пересоздаются, и не удаляются.
 *
 * Контракт (см. tasks/36-collection-synchronization/README.md): сервис
 * com.example.jpalab.service.ProductItemsSyncService (бин
 * 'productItemsSyncService'), метод
 *   ProductItemsSyncResult synchronizeItems(Long productId, List&lt;ProductItemDto&gt; incomingItems)
 *
 * Тест НЕ транзакционный: фикстура — committed-сохранения через
 * репозитории; реальное состояние БД — native-SELECT (JdbcTemplate).
 * До реализации тест красный: бина 'productItemsSyncService' нет.
 */
@SpringBootTest
class TASK01Test {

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
    void addsNewItem() {
        Long p1 = saveProduct("T36-01-P1");
        Long a = saveItem(p1, "A");

        ProductItemsSyncResult r = TaskTestSupport.invoke(requireService(),
                "synchronizeItems", new Class<?>[]{Long.class, List.class},
                p1, List.of(new ProductItemDto(null, "B")));

        assertThat(r.created())
                .as("DTO без id — созданный элемент").isEqualTo(1);
        assertThat(r.updated()).isZero();
        assertThat(r.deleted())
                .as("существующий элемент не удалён").isZero();
        assertThat(r.ignored()).isZero();

        assertThat(namesOf(p1))
                .as("в БД и старый, и новый элемент").containsExactlyInAnyOrder("A", "B");
        assertThat(idsOf(p1))
                .as("строка A не пересоздана — тот же id").contains(a);
    }
}
