package com.example.jpalab.repository;

import com.example.jpalab.entity.Category;
import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Тема 45, кейс 10: плоский отчёт «товар и его категория».
 */
public interface ScenarioProductReportRepository extends JpaRepository<Product, Long> {

    /**
     * Строка плоского отчёта: имя товара и его категория.
     */
    interface ProductCategoryRow {
        String getProductName();
        Category getCategory();
    }

    /**
     * Строки отчёта по товарам с именем из партии.
     */
    @Query("select p.name, p.category from Product p where p.name like :prefix order by p.id")
    List<ProductCategoryRow> findProductCategoryRows(@Param("prefix") String prefix);
}
