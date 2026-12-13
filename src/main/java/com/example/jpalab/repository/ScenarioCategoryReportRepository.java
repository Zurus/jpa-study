package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Тема 45, кейс 07: отчёт «товары категории + товар без категории».
 */
public interface ScenarioCategoryReportRepository extends JpaRepository<Product, Long> {

    /**
     * Товары указанной категории и товары БЕЗ категории (осиротевшие).
     */
    @Query("select p from Product p where p.category.name = :categoryName or p.category is null")
    List<Product> findInCategoryOrOrphaned(@Param("categoryName") String categoryName);
}
