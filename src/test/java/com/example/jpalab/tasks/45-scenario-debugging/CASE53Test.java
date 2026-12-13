package com.example.jpalab.tasks.t45;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.dto.ProductItemsSyncResult;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioItemReassignService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 53 (3/10): синхронизация коллекции с «чужим» id.
 *
 * <p>Фронт присылает «желаемое» состояние коллекции
 * {@code Product.items}. DTO со ссылкой на элемент ЧУЖОГО товара
 * (не принадлежащего синхронизируемому) обязан игнорироваться:
 * его строка не меняется и не «переезжает» к другому товару
 * (FK product_items.product_id остаётся на месте).</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioItemReassignService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE53Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioItemReassignService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T45-53-%')");
        jdbc.update("delete from products where name like 'T45-53-%'");
    }

    private Product saveProductWithItem(String name, String itemName) {
        Product product = Product.builder()
                .name(name)
                .price(BigDecimal.TEN)
                .stockQuantity(0)
                .build();
        ProductItem item = new ProductItem();
        item.setName(itemName);
        item.setProduct(product);
        product.getItems().add(item);
        return productRepository.save(product);
    }

    @Test
    void foreignItemIdIsIgnoredNotMoved() {
        Product productA = saveProductWithItem("T45-53-A", "T45-53-AX");
        Product productB = saveProductWithItem("T45-53-B", "T45-53-BY");

        Long foreignItemId;
        {
            List<String> names = jdbc.queryForList(
                    "select name from product_items where product_id = ? order by name",
                    String.class, productB.getId());
            assertThat(names).containsExactly("T45-53-BY");
            foreignItemId = jdbc.queryForObject(
                    "select id from product_items where name = 'T45-53-BY'",
                    Long.class);
        }

        // Желаемое состояние товара A:
        //  - «чужой» элемент (id элемента товара B) с новым именем;
        //  - новый элемент (id == null).
        // Элемент A-X в списке отсутствует — его удаляют.
        ProductItemsSyncResult result = service.syncItems(productA.getId(), List.of(
                new ProductItemDto(foreignItemId, "T45-53-STOLEN"),
                new ProductItemDto(null, "T45-53-NEW")));

        List<String> itemsB = jdbc.queryForList(
                "select name from product_items where product_id = ? order by name",
                String.class, productB.getId());
        assertThat(itemsB)
                .as("чужой элемент НЕ тронут: остаётся у товара B "
                        + "со старым именем")
                .containsExactly("T45-53-BY");

        List<String> itemsA = jdbc.queryForList(
                "select name from product_items where product_id = ? order by name",
                String.class, productA.getId());
        assertThat(itemsA)
                .as("у товара A: новый элемент создан, отсутствующий "
                        + "A-X удалён, чужой не переехал")
                .containsExactly("T45-53-NEW");

        assertThat(result.created())
                .as("создан 1 новый элемент")
                .isEqualTo(1);
        assertThat(result.updated())
                .as("ничего не обновлено: чужой id не применён")
                .isEqualTo(0);
        assertThat(result.deleted())
                .as("элемент, отсутствующий в желаемом состоянии, удалён")
                .isEqualTo(1);
        assertThat(result.ignored())
                .as("чужой id проигнорирован")
                .isEqualTo(1);
    }
}
