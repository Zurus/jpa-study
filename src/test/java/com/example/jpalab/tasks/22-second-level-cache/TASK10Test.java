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
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * TASK 10 (difficulty 10/10).
 * Финальный сценарий: устаревшее значение из SLC после внешнего
 * JDBC-UPDATE, целенаправленный evict и перечитание актуального
 * состояния из БД.
 */
@SpringBootTest
class TASK10Test {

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
    void evictAndReloadSeesExternalCommit() {
        Object service = requireService();
        Book b = seed("T10", new BigDecimal("10.00"));
        Long id = b.getId();

        stats().clear();
        Book first = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long firstSql = stats().getPrepareStatementCount();
        assertNotNull(first);
        assertEquals(1L, firstSql, "Первый find — 1 SELECT, запись кэширована");

        jdbc.update("update books set price = ? where id = ?", new BigDecimal("55.00"), id);

        stats().clear();
        Book stale = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long staleSql = stats().getPrepareStatementCount();
        assertEquals(0L, staleSql, "SLC отдаёт устаревшее значение без SQL");
        assertEquals(new BigDecimal("10.00"), stale.getPrice(), "Значение устарело (10.00 вместо 55.00)");

        stats().clear();
        Book fresh = tx.execute(s -> (Book) TaskTestSupport.invoke(service,
                "resetToDatabaseState", new Class<?>[]{Long.class}, id));
        long freshSql = stats().getPrepareStatementCount();
        assertNotNull(fresh);
        assertEquals(1L, freshSql,
                "resetToDatabaseState: evict + find = 1 SELECT из БД");
        assertEquals(new BigDecimal("55.00"), fresh.getPrice(),
                "После evict и перечитания должна вернуться актуальная цена из БД");

        stats().clear();
        Book cachedAgain = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long cachedAgainSql = stats().getPrepareStatementCount();
        assertNotNull(cachedAgain);
        assertEquals(0L, cachedAgainSql, "Актуальная запись снова в кэше: find без SQL");
        assertEquals(new BigDecimal("55.00"), cachedAgain.getPrice());
    }
}
