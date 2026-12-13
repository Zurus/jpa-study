package com.example.jpalab.tasks.t45;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioProductItemsSyncService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 36 (6/10): collection synchronization без проверки
 * принадлежности.
 *
 * Сценарий: фронт присылает «желаемое» содержимое коллекции
 * {@code Product.items} товара A (список {@code ProductItemDto}):
 * свой элемент (обновить имя), чужой элемент товара B (id из DTO
 * — обновлять НЕЛЬЗЯ: элемент не принадлежит синхронизируемому
 * товару) и новый элемент (создать). Сейчас сервис применяет id из
 * DTO без проверки принадлежности: «чужой» элемент товара B
 * переименовывается чужим синхронизатором.
 *
 * До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/ScenarioProductItemsSyncService.java)
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE36Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioProductItemsSyncService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T45-36-%')");
        jdbc.update("delete from products where name like 'T45-36-%'");
    }

    @Test
    void foreignItemIdIsNotAppliedToOtherProduct() {
        Product a = Product.builder()
                .name("T45-36-A")
                .price(BigDecimal.ONE)
                .stockQuantity(1)
                .build();
        ProductItem itemA = new ProductItem();
        itemA.setName("A-X");
        itemA.setProduct(a);
        a.getItems().add(itemA);
        a = productRepository.save(a);

        Product b = Product.builder()
                .name("T45-36-B")
                .price(BigDecimal.ONE)
                .stockQuantity(1)
                .build();
        ProductItem itemB = new ProductItem();
        itemB.setName("B-Y");
        itemB.setProduct(b);
        b.getItems().add(itemB);
        b = productRepository.save(b);

        service.sync(a.getId(), List.of(
                new ProductItemDto(itemA.getId(), "A-X-2"),  // свой элемент: обновить
                new ProductItemDto(itemB.getId(), "STOLEN"), // чужой элемент: не трогать
                new ProductItemDto(null, "A-NEW")            // новый элемент: создать
        ));

        List<String> namesOfB = jdbc.queryForList(
                "select name from product_items where product_id = ? order by name",
                String.class, b.getId());
        assertThat(namesOfB)
                .as("id чужого товара из DTO не должен применяться к его элементу")
                .containsExactly("B-Y");

        List<String> namesOfA = jdbc.queryForList(
                "select name from product_items where product_id = ? order by name",
                String.class, a.getId());
        assertThat(namesOfA)
                .as("свой элемент обновлён, новый элемент создан")
                .containsExactly("A-NEW", "A-X-2");
    }
}
