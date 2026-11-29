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
import org.hibernate.stat.CacheRegionStatistics;
import org.hibernate.stat.Statistics;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * TASK 01 (difficulty 1/10).
 * Включаем second-level cache для сущности Book:
 * аннотация @Cache(usage = ...) на Book и метод findById в BookCacheService.
 * Второй find в другой транзакции должен обслуживаться из SLC без SQL.
 */
@SpringBootTest
class TASK01Test {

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
    void entityIsServedFromSecondLevelCacheAcrossTransactions() {
        Object service = requireService();
        Book b = seed("T01", new BigDecimal("10.00"));
        Long id = b.getId();

        stats().clear();
        Book first = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long firstSql = stats().getPrepareStatementCount();
        assertNotNull(first);
        assertEquals(1L, firstSql,
                "Первый find в новой транзакции — промах SLC, должен выполнить 1 SELECT");

        Book second = tx.execute(s -> (Book) TaskTestSupport.invoke(service, "findById",
                new Class<?>[]{Long.class}, id));
        long totalSql = stats().getPrepareStatementCount();
        assertNotNull(second);
        assertEquals(1L, totalSql,
                "Второй find в другой транзакции должен попасть в SLC и не добавлять SQL\n"
                        + "(итого с момента clear: 1 SELECT от первого find)");
        assertEquals(new BigDecimal("10.00"), second.getPrice());

        CacheRegionStatistics region = stats().getCacheRegionStatistics(Book.class.getName());
        assertNotNull(region, "Не найдена статистика региона сущности " + Book.class.getName());
        assertEquals(1L, region.getMissCount(), "Ожидался ровно 1 промах региона сущности");
        assertEquals(1L, region.getHitCount(), "Ожидался ровно 1 хит региона сущности");
        assertEquals(1L, region.getPutCount(), "Ожидалось ровно 1 помещение записи в регион");
    }
}
