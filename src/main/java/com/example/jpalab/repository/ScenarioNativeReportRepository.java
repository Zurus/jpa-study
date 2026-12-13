package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Тема 45, кейс 11: native-отчёт склада.
 *
 * Отчёт читает строки напрямую из БД (native SQL), потому что BI
 * смотрит в ту же таблицу.
 */
public interface ScenarioNativeReportRepository extends JpaRepository<Product, Long> {

    /**
     * Товары с остатком больше указанного (native-запрос по таблице
     * {@code products}).
     */
    @Query(value = "select * from products where stockQuantity > :minStock order by id",
           nativeQuery = true)
    List<Product> findAboveStock(@Param("minStock") int minStock);
}
