package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 34: custom repository — скалярный агрегат.
 *
 * <p>Конвенция темы 34: базовый репозиторий + фрагмент
 * {@code <Base>Custom} с реализацией {@code <Base>Impl}. Логика
 * «сумма стоимости остатка по партии товаров» живёт во фрагменте.</p>
 */
public interface ScenarioStockValueRepository extends JpaRepository<Product, Long>,
        ScenarioStockValueRepositoryCustom {
}
