package com.example.jpalab.entity;

/**
 * Тема 37 (Aggregate consistency: Order и OrderItems): статус заказа.
 * Стартовое состояние колонки — NEW (значение {@code @Builder.Default}
 * в {@link Order#status}); переход в CANCELLED и запрет изменений
 * заказа — артефакты студента (задания 07–08).
 */
public enum OrderStatus {
    NEW,
    CONFIRMED,
    CANCELLED
}
