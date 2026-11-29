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
import org.hibernate.cache.spi.access.AccessType;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.persister.entity.EntityPersister;
import org.hibernate.stat.Statistics;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TASK 08 (difficulty 8/10).
 * Стратегия конкурентности: сменить usage на TRANSACTIONAL
 * и проверить её через мета-модель (EntityPersister → AccessType).
 */
@SpringBootTest
class TASK08Test {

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
    void transactionalConcurrencyStrategyIsConfigured() {
        Object service = requireService();

        SessionFactoryImplementor sfi = (SessionFactoryImplementor)
                em.unwrap(Session.class).getSessionFactory();
        EntityPersister persister = sfi.getRuntimeMetamodels().getMappingMetamodel()
                .getEntityDescriptor(Book.class.getName());
        assertTrue(persister.hasCache(),
                "У сущности Book должно быть включено кэширование (hasCache)");
        assertEquals(AccessType.TRANSACTIONAL, persister.getCacheAccessStrategy().getAccessType(),
                "Стратегия конкурентности должна быть TRANSACTIONAL");

        // Поведенческая проверка: кэширование после смены стратегии работает
        Book b = seed("T08", new BigDecimal("10.00"));
        Long id = b.getId();

        stats().clear();
        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, id);
            return null;
        });
        long firstSql = stats().getPrepareStatementCount();
        assertEquals(1L, firstSql, "Первый find — 1 SELECT");

        stats().clear();
        tx.execute(s -> {
            TaskTestSupport.invoke(service, "findById", new Class<?>[]{Long.class}, id);
            return null;
        });
        long secondSql = stats().getPrepareStatementCount();
        assertEquals(0L, secondSql, "Второй find — из SLC без SQL");
    }
}
