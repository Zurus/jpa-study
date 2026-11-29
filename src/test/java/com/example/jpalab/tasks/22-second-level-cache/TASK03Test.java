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
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * TASK 03 (difficulty 3/10).
 * DELETE удаляет запись из SLC: после удаления find вынужден идти в БД
 * (1 SELECT, результат null).
 */
@SpringBootTest
class TASK03Test {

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
    void deleteRemovesCacheEntry() {
        Object service = requireService();
        Book b = seed("T03", new BigDecimal("10.00"));
        Long id = b.getId();

        stats().clear();
        Book loaded = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long loadSql = stats().getPrepareStatementCount();
        assertEquals(1L, loadSql, "Первый find — промах SLC, 1 SELECT");

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "deleteBook", new Class<?>[]{Long.class}, id);
            return null;
        });

        stats().clear();
        Book afterDelete = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long afterDeleteSql = stats().getPrepareStatementCount();
        assertNull(afterDelete, "После DELETE find должен вернуть null");
        assertEquals(1L, afterDeleteSql,
                "DELETE должен удалить запись из SLC: find идёт в БД (1 SELECT)");
    }
}
