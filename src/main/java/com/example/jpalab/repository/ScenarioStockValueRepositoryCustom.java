package com.example.jpalab.repository;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 34: фрагмент кастомной логики репозитория.
 *
 * <p>{@code totalStockValue} — сумма {@code price * stockQuantity}
 * по товарам, имя которых начинается с {@code namePrefix},
 * у которых {@code stockQuantity >= minStock}.</p>
 */
public interface ScenarioStockValueRepositoryCustom {

    BigDecimal totalStockValue(String namePrefix, int minStock);
}
