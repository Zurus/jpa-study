package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;

/**
 * Тема 45, кейс 57: загрузка товаров для резервирования корзиной.
 */
public interface ScenarioBasketReserveRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByName(String name);

    /** Загрузка строки с блокировкой (резерв корзины). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.name = :name")
    Optional<Product> findForReserveByName(@Param("name") String name);
}
