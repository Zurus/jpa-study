package com.example.jpalab.tasks.t22;

import com.example.jpalab.entity.Book;
import com.example.jpalab.repository.BookRepository;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TASK 04 (difficulty 4/10).
 * Изменение через JDBC (не через Hibernate) SLC не видно:
 * find отдаёт устаревшее значение из кэша, запись при этом остаётся в регионе.
 */
@SpringBootTest
class TASK04Test {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private PlatformTransactionManager txManager;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager em;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(txManager);
    }

    @AfterEach
    void tearDown() {
        bookRepository.deleteAll();
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("bookCacheService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина 'bookCacheService'. "
                    + "Создайте @Service com.example.jpalab.service.BookCacheService в src/main/java.", e);
        }
    }

    private Statistics stats() {
        return em.unwrap(Session.class).getSessionFactory().getStatistics();
    }

    private Book seed(String title, BigDecimal price) {
        return tx.execute(s -> bookRepository.save(Book.builder()
                .title(title).price(price)
                .genres(new LinkedHashSet<>(List.of("NONE"))).build()));
    }

    @Test
    void externalJdbcChangeIsNotVisibleThroughCache() {
        Object service = requireService();
        Book b = seed("T04", new BigDecimal("10.00"));
        Long id = b.getId();

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, id);
            return null;
        });

        jdbc.update("update books set price = ? where id = ?", new BigDecimal("99.00"), id);

        stats().clear();
        Book reread = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long rereadSql = stats().getPrepareStatementCount();
        assertEquals(0L, rereadSql, "SLC не знает о внешнем JDBC-UPDATE: find без SQL");
        assertEquals(new BigDecimal("10.00"), reread.getPrice(),
                "SLC должен отдать устаревшее (кешированное) значение");

        Boolean cached = tx.execute(s -> (Boolean) TaskTestSupport.invoke(service, "isBookCached",
                new Class<?>[]{Long.class}, id));
        assertTrue(cached, "Запись должна остаться в регионе SLC (внешнее изменение не инвалидирует кэш)");

        BigDecimal inDb = jdbc.queryForObject("select price from books where id = ?",
                BigDecimal.class, id);
        assertEquals(new BigDecimal("99.00"), inDb, "В самой БД цена уже другая");
    }
}
