package com.example.jpalab.dto;

import java.math.BigDecimal;

/**
 * Тема 37 (Aggregate consistency: Order и OrderItems): входной DTO
 * элемента заказа.
 *
 * <p>{@code id == null} — новый элемент (создать); {@code id != null} —
 * существующий элемент (обновить, при условии принадлежности его заказу).
 * {@code productId} — идентификатор товара в таблице products; цена и
 * количество фиксируются в элементе (ссылка на актуальный
 * Product.price при сохранении не читается).</p>
 */
public record OrderItemDto(Long id, Long productId, int quantity, BigDecimal price) {
}
