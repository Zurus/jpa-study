package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

/**
 * Тема 45, кейс 20: резервирование остатка.
 */
public interface ScenarioReserveRepository extends JpaRepository<Product, Long> {

    /**
     * Загрузка товара с блокировкой строки на запись
     * (SELECT ... FOR UPDATE).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findByName(String name);
}
