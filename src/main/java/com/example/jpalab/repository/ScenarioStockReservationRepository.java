package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Тема 45, кейс 40: загрузка товара под резервирование остатка.
 */
public interface ScenarioStockReservationRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByName(String name);
}
