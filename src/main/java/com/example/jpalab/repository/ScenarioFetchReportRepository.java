package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Тема 45, кейс 17: загрузка партии товаров для отчёта
 * «товар и его категория».
 */
public interface ScenarioFetchReportRepository extends JpaRepository<Product, Long> {

    /**
     * Партия товаров по префиксу имени. Контракт отчёта: вся партия
     * (включая категории для чтения) загружается ОДНИМ запросом.
     */
    List<Product> findBatchByNameStartingWith(String namePrefix);
}
