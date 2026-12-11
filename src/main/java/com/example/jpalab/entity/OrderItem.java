package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.Version;

import java.math.BigDecimal;

/**
 * Тема 37 (Aggregate consistency: Order и OrderItems): элемент заказа —
 * запись коллекции {@link Order#items}.
 *
 * Стартовый код: маппинг готов; прикладная логика согласованности
 * агрегата (создание/синхронизация, пересчёт totalAmount, проверки,
 * запрет изменений CANCELLED-заказа) — артефакт студента
 * (OrderAggregateService).
 */
@Entity
@Table(name = "order_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Товар, входящий в заказ (FK order_items.product_id).
     * DTO-контракт темы передаёт именно productId; проверку его
     * существования выполняет сервис студента (задание 09).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    /** Цена элемента на момент заказа (не ссылка на Product.price). */
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    /** Владелец связи: элемент принадлежит заказу (FK order_items.order_id). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /**
     * Тема 43 (Optimistic locking для агрегата): собственная версия
     * строки order_items (стартовый код). Обновление элемента
     * инкрементирует именно ЭТУ версию, а не версию корня Order
     * (задание 10); конфликт при устаревшем обновлении элемента —
     * задание 04.
     */
    @Version
    @Column(name = "version")
    private Long version;
}
