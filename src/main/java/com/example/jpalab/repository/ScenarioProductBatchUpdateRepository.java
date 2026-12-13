package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Тема 45, кейс 44: поиск товара по имени для пакетного
 * обновления цен.
 */
public interface ScenarioProductBatchUpdateRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByName(String name);
}
