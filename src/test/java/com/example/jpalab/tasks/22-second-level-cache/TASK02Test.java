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
 * TASK 02 (difficulty 2/10).
 * UPDATE внутри транзакции должен обновить запись SLC:
 * следующий find в новой транзакции видит новую цену и не выполняет SQL
 * (READ_WRITE/TRANSACTIONAL перезаписывают entry с новой версией).
 */
@SpringBootTest
class TASK02Test {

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
    void updateInTransactionRewritesCacheEntryInPlace() {
        Object service = requireService();
        Book b = seed("T02", new BigDecimal("10.00"));
        Long id = b.getId();

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, id);
            return null;
        });

        Book updated = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "updatePrice",
                new Class<?>[]{Long.class, BigDecimal.class}, id, new BigDecimal("77.00")));
        assertNotNull(updated);
        assertEquals(new BigDecimal("77.00"), updated.getPrice());

        stats().clear();
        Book reread = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long rereadSql = stats().getPrepareStatementCount();
        assertNotNull(reread);
        assertEquals(0L, rereadSql,
                "После UPDATE запись SLC должна быть обновлена: find без SQL");
        assertEquals(new BigDecimal("77.00"), reread.getPrice(),
                "SLC должен отдать новую цену, записанную в транзакции UPDATE");
    }
}
