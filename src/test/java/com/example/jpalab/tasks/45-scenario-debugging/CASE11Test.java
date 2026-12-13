package com.example.jpalab.tasks.t45;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import com.example.jpalab.repository.ScenarioNativeReportRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тема 45, кейс 11 (1/10): @Query с native query.
 *
 * Сценарий: складской отчёт читает строки напрямую из БД (native SQL —
 * BI смотрит в ту же таблицу {@code products}). Отчёт не выполняется
 * вообще: запрос падает на уровне БД.
 *
 * До исправления тест красный. Найди баг в native-запросе
 * (src/main/java/com/example/jpalab/repository/ScenarioNativeReportRepository.java)
 * и исправь его. Тест менять нельзя.
 */
@DataJpaTest
class CASE11Test {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ScenarioNativeReportRepository reportRepository;

    @PersistenceContext
    private EntityManager em;

    @Test
    void nativeReportFindsProductsAboveStock() {
        productRepository.save(Product.builder()
                .name("T45-11-LOW")
                .price(new BigDecimal("10.00"))
                .stockQuantity(5)
                .build());
        productRepository.save(Product.builder()
                .name("T45-11-HIGH")
                .price(new BigDecimal("20.00"))
                .stockQuantity(10)
                .build());
        em.flush();
        em.clear();

        List<Product> rows = reportRepository.findAboveStock(6);

        assertThat(rows)
                .extracting(Product::getName)
                .as("native-отчёт: только товар с остатком больше 6")
                .containsExactly("T45-11-HIGH");
    }
}
