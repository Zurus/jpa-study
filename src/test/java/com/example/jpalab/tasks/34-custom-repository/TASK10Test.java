package com.example.jpalab.tasks.t34;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.CategoryRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 34, задание 10. ЛОВУШКА темы: fragment-методы вызываются БЕЗ
 * транзакции — прокси репозитория транзакцию для них НЕ открывает
 * (в отличие от derived/@Query-методов). Чтение при этом ТИХО работает
 * (Hibernate исполняет запрос в режиме auto-commit), а запись без
 * @Transactional ТИХО ТЕРЯЕТСЯ: сущность «изменена» в памяти, метод
 * отработал без исключений, а в БД — старые значения.
 *
 * Контракт: метод
 *   int bumpStockInCategory(String categoryName, int delta)
 * — увеличивает stockQuantity каждого товара категории на delta и
 *   ВЕРНЯЕТ число изменённых товаров; изменение ОБЯЗАТЕЛЬНО должно попасть
 *   в БД (т.е. реализация сама обеспечивает транзакцию — @Transactional
 *   на методе реализации).
 *
 * Тест проверяет БД native-SELECT-ом: без транзакции stock не изменится
 * (запись потеряна) и тест красный; с транзакцией — 3 row-level UPDATE
 * (flush dirty-граф на commit) видны в SQL-логе.
 *
 * Фикстура T34-A: stocks 1, 4, 1; delta = 10 ⇒ 11, 14, 11; B не тронут.
 */
@SpringBootTest
class TASK10Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private Category catA;
    private Category catB;

    @BeforeEach
    void seed() {
        catA = categoryRepository.save(Category.builder().name("T34-A").build());
        catB = categoryRepository.save(Category.builder().name("T34-B").build());
        saveProduct("T34-A1", "10", 1, catA);
        saveProduct("T34-A2", "5", 4, catA);
        saveProduct("T34-A3", "50", 1, catA);
        saveProduct("T34-B1", "25", 1, catB);
        saveProduct("T34-B2", "25", 2, catB);
    }

    @AfterEach
    void cleanup() {
        jdbc.execute("delete from products where name like 'T34-%'");
        jdbc.execute("delete from categories where name like 'T34-%'");
    }

    private void saveProduct(String name, String price, int stock, Category c) {
        productRepository.save(Product.builder()
                .name(name).price(new BigDecimal(price))
                .stockQuantity(stock).category(c).build());
    }

    private <T> T capture(Supplier<T> action) {
        SqlCapture.start();
        try {
            return action.get();
        } finally {
            SqlCapture.stop();
        }
    }

    private long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    private Long stockOf(String productName) {
        return jdbc.queryForObject(
                "select stock_quantity from products where name = ?", Long.class, productName);
    }

    @Test
    void fragmentWriteNeedsOwnTransaction() {
        Integer changed = capture(() -> TaskTestSupport.invoke(productRepository,
                "bumpStockInCategory", new Class<?>[]{String.class, int.class},
                "T34-A", 10));
        assertThat(changed).isEqualTo(3);

        // БД (native, мимо persistence context): изменение ДОЛЖНО быть в строках
        assertThat(stockOf("T34-A1")).isEqualTo(11L); // было 1
        assertThat(stockOf("T34-A2")).isEqualTo(14L); // было 4
        assertThat(stockOf("T34-A3")).isEqualTo(11L); // было 1
        // чужая категория не тронута
        assertThat(stockOf("T34-B1")).isEqualTo(1L);
        assertThat(stockOf("T34-B2")).isEqualTo(2L);

        List<String> sql = SqlCapture.statements();
        // 1 SELECT (загрузка managed-сущностей) + 3 row-level UPDATE
        // (dirty-checking flush на commit транзакции реализации)
        assertThat(count(sql, "select")).as("один SELECT, факт: " + sql).isEqualTo(1);
        assertThat(count(sql, "update products")).as("3 row-level UPDATE, факт: " + sql).isEqualTo(3);
    }
}
