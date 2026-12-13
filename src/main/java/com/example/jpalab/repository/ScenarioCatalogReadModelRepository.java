package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Тема 45, кейс 46: выборка товаров по префиксу имени для read
 * model каталога.
 */
public interface ScenarioCatalogReadModelRepository extends JpaRepository<Product, Long> {

    List<Product> findByNameStartingWith(String namePrefix);
}
