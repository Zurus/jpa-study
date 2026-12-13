package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 45: выборка товаров с ценой не ниже заданной
 * страницами ({@code Pageable} задаётся вызывающим кодом).
 */
public interface ScenarioPriceReportRepository extends JpaRepository<Product, Long> {

    Page<Product> findByPriceGreaterThanEqual(BigDecimal minPrice, Pageable pageable);
}
