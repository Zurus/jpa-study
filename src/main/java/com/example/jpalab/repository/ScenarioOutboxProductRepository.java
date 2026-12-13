package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Тема 45, кейс 42: поиск товара по имени для сервиса создания
 * заказа с публикацией события в outbox.
 */
public interface ScenarioOutboxProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByName(String name);
}
