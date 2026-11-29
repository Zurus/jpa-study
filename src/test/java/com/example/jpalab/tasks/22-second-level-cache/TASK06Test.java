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

/**
 * TASK 06 (difficulty 6/10).
 * Изменение коллекции (addGenre) инвалидирует запись коллекции в SLC:
 * следующий доступ перечитывает коллекцию из БД (1 SQL), сущность — из кэша.
 */
@SpringBootTest
class TASK06Test {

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

    private Book seed(String title, BigDecimal price, String... genres) {
        return tx.execute(s -> bookRepository.save(Book.builder()
                .title(title).price(price)
                .genres(new LinkedHashSet<>(List.of(genres))).build()));
    }

    @Test
    void collectionChangeInvalidatesCacheEntry() {
        Object service = requireService();
        Book b = seed("T06", new BigDecimal("10.00"), "A");
        Long id = b.getId();

        List<String> baseline = tx.execute(s -> (List<String>) TaskTestSupport.invoke(service,
                "genresOf", new Class<?>[]{Long.class}, id));
        assertEquals(List.of("A"), baseline, "Базовый список жанров");

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "addGenre", new Class<?>[]{Long.class, String.class},
                    id, "SALE");
            return null;
        });

        stats().clear();
        List<String> after = tx.execute(s -> (List<String>) TaskTestSupport.invoke(service,
                "genresOf", new Class<?>[]{Long.class}, id));
        long afterSql = stats().getPrepareStatementCount();
        assertEquals(List.of("A", "SALE"), after,
                "После изменения коллекции SLC должен отдать новое содержимое");
        assertEquals(1L, afterSql,
                "Коллекция перечитана из БД (1 SQL); сущность взята из SLC");
    }
}
