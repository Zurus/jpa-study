package com.example.jpalab.tasks.t36;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import com.example.jpalab.repository.ProductItemRepository;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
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
 * Тема 36, задание 10. Ловушка: «полная замена» коллекции через
 * setItems(). На маппинге cascade = ALL + orphanRemoval (t.e.
 * all-delete-orphan) Hibernate не допускает REPLACEMENT коллекции:
 * при flush старая коллекция уже не ссылается из сущности, и
 * commit падает с HibernateException «A collection with
 * cascade="all-delete-orphan" was no longer referenced by the
 * owning entity instance». Транзакция откатывается целиком: в
 * перехваченном SQL видны INSERTы новых transient-элементов, но
 * строк в БД они не оставили, DELETE не было вовсе — состояние
 * не изменилось. Ловушка опасна тем, что «заменой» можно молча
 * потерять/пересоздать элементы; правильный паттерн — изменение
 * УПРАВЛЯЕМОЙ коллекции на месте (remove/add), что делает
 * synchronizeItems (задания 01–08).
 *
 * Контракт задания: метод сервиса
 *   Object[] naiveReplaceAll(Long productId, List&lt;ProductItemDto&gt; incoming)
 * — наивно: em.find(productId), собрать НОВЫЕ transient ProductItem
 * из DTO (id ставится, если в DTO есть), p.setItems(новый список),
 * commit; поймать исключение commit (если оно есть). Вернуть
 * Object[]{committed, errorMessage, idsBefore, idsAfter} — boolean,
 * String (null при успехе), два List&lt;Long&gt; (id до/после,
 * по возрастанию, native-SELECT).
 *
 * Тест НЕ транзакционный: SQL — SqlCapture; состояние БД —
 * native-SELECT. До реализации красный: бина 'productItemsSyncService'
 * нет.
 */
@SpringBootTest
class TASK10Test {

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

    private static long count(List<String> sql, String pattern) {
        return sql.stream().filter(q -> q.toLowerCase().contains(pattern)).count();
    }

    @Test
    @SuppressWarnings("unchecked")
    void naiveSetItemsReplacesAll() {
        Long p1 = saveProduct("T36-10-P1");
        Long a = saveItem(p1, "A");
        Long b = saveItem(p1, "B");

        Object[] r;
        SqlCapture.start();
        try {
            r = TaskTestSupport.invoke(requireService(),
                    "naiveReplaceAll", new Class<?>[]{Long.class, List.class},
                    p1, List.of(
                            new ProductItemDto(null, "A"),
                            new ProductItemDto(null, "B")));
        } finally {
            SqlCapture.stop();
        }
        List<String> sql = SqlCapture.statements();

        assertThat(r).as("отчёт [committed, errorMessage, idsBefore, idsAfter]").hasSize(4);
        assertThat(r[0])
                .as("commit не выполнен: транзакция оборвана").isEqualTo(false);
        assertThat((String) r[1])
                .as("Hibernate отказывается работать с заменённой orphanRemoval-коллекцией")
                .contains("no longer referenced");
        assertThat((List<Long>) r[2]).as("id до вызова").containsExactly(a, b);
        assertThat((List<Long>) r[3])
                .as("id после вызова: ни одна строка не изменилась (откат)")
                .containsExactly(a, b);

        assertThat(idsOf(p1)).as("состояние БД не изменилось").containsExactly(a, b);
        assertThat(namesOf(p1)).containsExactlyInAnyOrder("A", "B");
        assertThat(count(sql, "delete from product_items"))
                .as("старые строки не удалялись вообще: " + sql).isZero();
        assertThat(count(sql, "insert into product_items"))
                .as("INSERTы новых transient-элементов выполнены, но откатились: " + sql)
                .isEqualTo(2);
    }
}
