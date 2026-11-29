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
 * TASK 05 (difficulty 5/10).
 * Кэширование коллекции: @Cache(usage = ...) на поле genres.
 * Второй доступ в новой транзакции — и сущность, и коллекция из SLC, без SQL.
 */
@SpringBootTest
class TASK05Test {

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
    void elementCollectionIsCachedAcrossTransactions() {
        Object service = requireService();
        Book b = seed("T05", new BigDecimal("10.00"), "A", "B");
        Long id = b.getId();

        stats().clear();
        List<String> first = tx.execute(s -> (List<String>) TaskTestSupport.invoke(service,
                "genresOf", new Class<?>[]{Long.class}, id));
        long firstSql = stats().getPrepareStatementCount();
        assertEquals(List.of("A", "B"), first, "Первый запрос должен вернуть жанры из БД");
        assertEquals(2L, firstSql,
                "Первый доступ: 1 SELECT сущности + 1 SELECT коллекции = 2 SQL");

        stats().clear();
        List<String> second = tx.execute(s -> (List<String>) TaskTestSupport.invoke(service,
                "genresOf", new Class<?>[]{Long.class}, id));
        long secondSql = stats().getPrepareStatementCount();
        assertEquals(List.of("A", "B"), second, "Второй запрос должен вернуть те же жанры");
        assertEquals(0L, secondSql,
                "Второй доступ в новой транзакции: и сущность, и коллекция из SLC — без SQL");
    }
}
