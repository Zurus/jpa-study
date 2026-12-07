package com.example.jpalab.dto;

/**
 * Тема 36 (Collection synchronization from DTO): входной DTO элемента
 * Product.items, который присылает фронт.
 *
 * <p>{@code id == null} — новый элемент (создать);
 * {@code id != null} — существующий элемент (обновить), при условии,
 * что элемент принадлежит синхронизируемому Product
 * (чужой/несуществующий id — не применять).</p>
 */
public record ProductItemDto(Long id, String name) {
}
