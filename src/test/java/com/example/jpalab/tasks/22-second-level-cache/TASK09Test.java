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
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * TASK 09 (difficulty 9/10).
 * Выгрузка всего региона сущности: evictEntityData(Book.class).
 * Все записи сущности исчезают из кэша, статистика региона
 * показывает два промаха после перечитывания.
 */
@SpringBootTest
class TASK09Test {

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
    void evictWholeEntityRegion() {
        Object service = requireService();
        Book a = seed("T09-A", new BigDecimal("10.00"));
        Book c = seed("T09-B", new BigDecimal("20.00"));
        Long idA = a.getId();
        Long idC = c.getId();

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, idA);
            return null;
        });
        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, idC);
            return null;
        });

        tx.execute(s -> {
            TaskTestSupport.invoke(service, "evictAllBookEntries", new Class<?>[]{}, new Object[]{});
            return null;
        });

        Boolean aCached = tx.execute(s -> (Boolean) TaskTestSupport.invoke(service, "isBookCached",
                new Class<?>[]{Long.class}, idA));
        Boolean cCached = tx.execute(s -> (Boolean) TaskTestSupport.invoke(service, "isBookCached",
                new Class<?>[]{Long.class}, idC));
        assertFalse(aCached, "После выгрузки региона запись A должна исчезнуть из кэша");
        assertFalse(cCached, "После выгрузки региона запись B должна исчезнуть из кэша");

        stats().clear();
        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, idA);
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, idC);
            return null;
        });
        long reloadSql = stats().getPrepareStatementCount();
        assertEquals(2L, reloadSql, "Обе записи перечитаны из БД: 2 SELECT");

        CacheRegionStatistics region = stats().getCacheRegionStatistics(Book.class.getName());
        assertEquals(2L, region.getMissCount(), "В регионе должны быть 2 промаха после выгрузки");
    }
}
