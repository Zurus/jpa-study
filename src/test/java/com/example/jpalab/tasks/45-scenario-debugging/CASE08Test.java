package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 08 (8/10): Pageable без сортировки.
 *
 * Сценарий: каталог листают постранично. Бизнес-правило: страницы
 * упорядочены по цене по возрастанию, при равных ценах — по имени
 * по возрастанию. {@code ScenarioCatalogService.pageByPrice} отдаёт
 * страницы в ДРУГОМ порядке — при перелистывании товары «прыгают».
 *
 * Тест НЕ транзакционный; порядок проверяется по содержимому страниц.
 *
 * До исправления тест красный. Найди баг в
 * src/main/java/com/example/jpalab/service/ScenarioCatalogService.java
 * и исправь его. Тест менять нельзя.
 */
@SpringBootTest
class CASE08Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ApplicationContext applicationContext;

    @AfterEach
    void cleanup() {
        jdbc.update("delete from products where name like 'T45-08-%'");
    }

    @Test
    void catalogPagesAreOrderedByPriceThenName() {
        // порядок вставки намеренно отличается от требуемого порядка
        save("T45-08-C", "300.00");
        save("T45-08-B", "100.00");
        save("T45-08-A", "200.00");
        save("T45-08-D", "200.00");

        Object service = applicationContext.getBean("scenarioCatalogService");

        Page<Product> page0 = TaskTestSupport.invoke(service, "pageByPrice",
                new Class<?>[]{long.class, int.class}, 0L, 2);
        Page<Product> page1 = TaskTestSupport.invoke(service, "pageByPrice",
                new Class<?>[]{long.class, int.class}, 1L, 2);

        assertThat(page0.getTotalElements())
                .as("всего товаров в каталоге — 4")
                .isEqualTo(4L);
        assertThat(page0.getContent())
                .extracting(Product::getName)
                .as("страница 0: цена по возрастанию, при равенстве — имя")
                .containsExactly("T45-08-B", "T45-08-A");
        assertThat(page1.getContent())
                .extracting(Product::getName)
                .as("страница 1")
                .containsExactly("T45-08-D", "T45-08-C");
    }

    private void save(String name, String price) {
        productRepository.save(Product.builder()
                .name(name)
                .price(new BigDecimal(price))
                .stockQuantity(1)
                .build());
    }
}
