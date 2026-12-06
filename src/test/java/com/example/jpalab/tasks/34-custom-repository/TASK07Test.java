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
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 34, задание 07. Комбинация форм запросов: реализация НЕ пишет собственный
 * JPQL, а склеивает СОБСТВЕННЫЕ derived-методы репозитория —
 * findByCategoryName(String) и findByNameIn(List&lt;String&gt;) — и берёт
 * пересечение в Java. Фрагмент получает доступ к прокси репозитория
 * самоинъекцией @Lazy (цикл «репозиторий → фрагмент → репозиторий»
 * разрывает ленивая прокси).
 *
 * Контракт:
 *  1. студент добавляет в ProductRepository ДВА derived-метода:
 *       List&lt;Product&gt; findByCategoryName(String name);
 *       List&lt;Product&gt; findByNameIn(List&lt;String&gt; names);
 *  2. фрагмент-метод
 *       List&lt;Product&gt; productsInCategoryWithNames(String categoryName, List&lt;String&gt; names)
 *     — пересечение двух выборок (товар и в категории, и с именем из списка),
 *     сортировка по имени asc; результат пуст, если пересечение пусто.
 *
 * Фикстура: категория T34-A = {A1, A2, A3}; names = {A1, A3, B1}
 * ⇒ пересечение = [A1, A3] (B1 — чужая категория, A2 — не в списке).
 */
@SpringBootTest
class TASK07Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        Category a = categoryRepository.save(Category.builder().name("T34-A").build());
        Category b = categoryRepository.save(Category.builder().name("T34-B").build());
        saveProduct("T34-A1", "10", 1, a);
        saveProduct("T34-A2", "5", 4, a);
        saveProduct("T34-A3", "50", 1, a);
        saveProduct("T34-B1", "25", 1, b);
        saveProduct("T34-B2", "25", 2, b);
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

    @Test
    void composesOwnDerivedQueries() {
        @SuppressWarnings("unchecked")
        List<Product> result = capture(() -> TaskTestSupport.invoke(productRepository,
                "productsInCategoryWithNames",
                new Class<?>[]{String.class, List.class},
                "T34-A", List.of("T34-A1", "T34-A3", "T34-B1")));

        List<String> names = result.stream().map(Product::getName).collect(Collectors.toList());
        assertThat(names).containsExactly("T34-A1", "T34-A3");

        List<String> sql = SqlCapture.statements();
        // ровно два SELECT: по одному на каждый derived-выбор;
        // своего JPQL в реализации нет
        assertThat(count(sql, "select")).as("ровно 2 SELECT, факт: " + sql).isEqualTo(2);
    }
}
