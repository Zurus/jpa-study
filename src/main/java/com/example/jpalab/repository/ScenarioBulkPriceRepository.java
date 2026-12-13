package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * Тема 45, кейс 60: выборки пакетного обновления цен по категории.
 */
public interface ScenarioBulkPriceRepository extends JpaRepository<Product, Long> {

    List<Product> findByCategoryName(String categoryName);

    /** Bulk-обновление цены всех товаров категории одним запросом. */
    @Modifying
    @Query("update Product p set p.price = :price where p.category.name = :categoryName")
    int bulkSetPrice(@Param("categoryName") String categoryName,
                     @Param("price") BigDecimal price);
}
