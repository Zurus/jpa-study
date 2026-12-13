package com.example.jpalab.dto;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 46: read model товара — плоская DTO без JPA-ссылок.
 *
 * <p>Read model — «фотография» сущности для внешнего потребителя:
 * скаляры и имена, без прокси и ленивых ссылок. {@code categoryName}
 * — имя категории (или null, если товара нет категории).</p>
 */
public record ProductReadModel(Long id, String name, BigDecimal price, String categoryName) {
}
