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
 * TASK 07 (difficulty 7/10).
 * Явная выгрузка одной записи: evictEntityData(Book.class, id).
 * Следующий find идёт в БД (1 SQL) и заново кладёт запись в кэш,
 * ещё следующий — снова без SQL.
 */
@SpringBootTest
class TASK07Test {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private PlatformTransactionManager txManager;

    @Autowired
    private ApplicationContext applicationContext;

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
    void evictSingleEntryForcesDbReload() {
        Object service = requireService();
        Book b = seed("T07", new BigDecimal("10.00"));
        Long id = b.getId();

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, id);
            return null;
        });

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "evictBook", new Class<?>[]{Long.class}, id);
            return null;
        });

        stats().clear();
        Book afterEvict = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long afterEvictSql = stats().getPrepareStatementCount();
        assertNotNull(afterEvict);
        assertEquals(1L, afterEvictSql,
                "После evict запись отсутствует: find выполняет 1 SELECT и кладёт запись обратно в кэш");

        stats().clear();
        Book again = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long againSql = stats().getPrepareStatementCount();
        assertNotNull(again);
        assertEquals(0L, againSql, "Запись снова в кэше: следующий find без SQL");
    }
}
