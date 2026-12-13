package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Тема 45, кейс 41: поиск товара по idempotency key
 * ({@code external_sku} — инфраструктура темы 41).
 */
public interface ScenarioIdempotentCatalogRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByExternalSku(String externalSku);
}
