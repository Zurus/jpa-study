package com.example.jpalab.tasks.t26;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.sql.SqlCapture;
import com.example.jpalab.tasks.BatchingSupport;
import com.example.jpalab.tasks.TaskTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 26, задание 05 (5/10): развенчанный миф — @Version не отменяет
 * батчинг UPDATE в Hibernate 6: 20 версионных UPDATE с batch_size=10
 * уходят в БД ОДНИМ SQL-выражением (UPDATE ... WHERE id=? AND version=?).
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.jdbc.batch_size=10")
class TASK05Test {

    private static final String PREFIX = "T26-05";

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApplicationContext applicationContext;

    private TransactionTemplate tx;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
    }

    @AfterEach
    void cleanup() {
        tx.executeWithoutResult(status -> productRepository.deleteAll());
    }

    private Object requireService() {
        try {
            return applicationContext.getBean("jdbcBatchingService");
        } catch (Exception e) {
            throw new AssertionError("Задание не реализовано: в контексте нет бина "
                    + "'jdbcBatchingService'. Создайте @Service "
                    + "com.example.jpalab.service.JdbcBatchingService в src/main/java.", e);
        }
    }

    private List<String> capture(Runnable action) {
        SqlCapture.start();
        try {
            action.run();
        } finally {
            SqlCapture.stop();
        }
        return SqlCapture.statements();
    }

    private void seed(int n) {
        tx.executeWithoutResult(status -> {
            List<Product> items = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                items.add(Product.builder()
                        .name(PREFIX + " P" + i)
                        .price(new BigDecimal("10.00"))
                        .stockQuantity(1)
                        .build());
            }
            productRepository.saveAll(items);
        });
    }

    @Test
    void versionedUpdatesAreBatchedToo() {
        int n = 20;
        seed(n);
        assertThat(productRepository.count()).as("предиус: в таблице ровно n товаров").isEqualTo(n);
        List<String> sql = capture(() -> {
            Integer bumped = TaskTestSupport.invoke(requireService(), "bumpVersionedProducts",
                    new Class<?>[]{int.class}, n);
            assertThat(bumped).as("bumpVersionedProducts должна вернуть число обновлённых товаров")
                    .isEqualTo(n);
        });
        assertThat(BatchingSupport.count(sql, BatchingSupport.UPDATE_PRODUCTS))
                .as("@Version не отменяет батчинг UPDATE в Hibernate 6: 20 UPDATE = 1 SQL-выражение")
                .isEqualTo(1);
        List<Product> all = productRepository.findAll();
        assertThat(all).hasSize(n);
        assertThat(all).allSatisfy(p -> {
            assertThat(p.getPrice()).as("цена увеличена на 1").isEqualByComparingTo("11.00");
            assertThat(p.getVersion()).as("оптимистичная версия увеличена").isEqualTo(1L);
        });
    }
}
