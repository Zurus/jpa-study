package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.service.ScenarioBulkCategoryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 51 (1/10): bulk delete и orphanRemoval.
 *
 * <p>«Чистка» категории: удалить все её товары, категорию
 * оставить. У товаров есть элементы {@code product_items}
 * (связь с cascade = ALL + orphanRemoval, тема 31): при
 * правильном удалении вместе с товаром уходят и элементы.
 * Сейчас метод использует bulk-DELETE, который не проходит
 * через JPA: cascade не срабатывает, дочерние строки остаются,
 * внешний ключ product_items.product_id нарушается.</p>
 *
 * <p>До исправления тест красный. Найди баг
 * (src/main/java/com/example/jpalab/service/
 * ScenarioBulkCategoryService.java) и исправь его.
 * Тест менять нельзя.</p>
 */
@SpringBootTest
class CASE51Test {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioBulkCategoryService service;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from product_items where product_id in "
                + "(select id from products where name like 'T45-51-%')");
        jdbc.update("delete from products where name like 'T45-51-%'");
        jdbc.update("delete from categories where name like 'T45-51-%'");
    }

    private Product saveProductWithItems(String name, Category category, String... itemNames) {
        Product product = Product.builder()
                .name(name)
                .price(BigDecimal.TEN)
                .stockQuantity(0)
                .category(category)
                .build();
        for (String itemName : itemNames) {
            ProductItem item = new ProductItem();
            item.setName(itemName);
            item.setProduct(product);
            product.getItems().add(item);
        }
        return productRepository.save(product);
    }

    @Test
    void deleteCategoryProductsRemovesTheirItems() {
        Category category = categoryRepository.save(
                Category.builder().name("T45-51-CAT").build());
        saveProductWithItems("T45-51-P1", category, "T45-51-I1", "T45-51-I2");
        saveProductWithItems("T45-51-P2", category, "T45-51-I3");

        int deleted = service.deleteProductsOfCategory(category.getId());

        assertThat(deleted)
                .as("возвращено число удалённых товаров")
                .isEqualTo(2);

        Integer productsLeft = jdbc.queryForObject(
                "select count(*) from products where category_id = ?",
                Integer.class, category.getId());
        assertThat(productsLeft)
                .as("все товары категории удалены")
                .isZero();

        Integer itemsLeft = jdbc.queryForObject(
                "select count(*) from product_items where product_id in "
                        + "(select id from products where category_id = ?)",
                Integer.class, category.getId());
        Integer orphanItems = jdbc.queryForObject(
                "select count(*) from product_items p where not exists "
                        + "(select 1 from products pr where pr.id = p.product_id)",
                Integer.class);
        assertThat(itemsLeft)
                .as("у удалённых товаров не осталось элементов")
                .isZero();
        assertThat(orphanItems)
                .as("осиротевших строк product_items нет: элементы "
                        + "удалены вместе с товарами")
                .isZero();

        Integer categoryLeft = jdbc.queryForObject(
                "select count(*) from categories where id = ?",
                Integer.class, category.getId());
        assertThat(categoryLeft)
                .as("сама категория остаётся")
                .isEqualTo(1);
    }
}
