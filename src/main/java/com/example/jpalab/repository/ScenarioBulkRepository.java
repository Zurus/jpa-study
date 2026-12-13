package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Тема 45, кейс 09: массовая правка остатков по партии товаров.
 */
public interface ScenarioBulkRepository extends JpaRepository<Product, Long> {

    /**
     * Массовое изменение остатка у всех товаров с именем из партии
     * (одно bulk-выражение на всю партию).
     */
    @Modifying
    @Query("update Product p set p.stockQuantity = :stock where p.name like :prefix")
    int setStockByPrefix(@Param("prefix") String prefix, @Param("stock") int stock);
}
