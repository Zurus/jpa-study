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

/**
 * Тема 36 (Collection synchronization from DTO): элемент товара —
 * запись коллекции {@link Product#items}.
 *
 * Стартовый код: маппинг готов; прикладная логика синхронизации
 * коллекции с входным DTO — артефакт студента (ProductItemsSyncService).
 */
@Entity
@Table(name = "product_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /**
     * Позиция (порядок) элемента в коллекции Product.items — часть
     * доменной модели (тема 36, задание 08): значение назначает сервис
     * синхронизации. В стартовом состоянии — null.
     */
    private Integer position;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;
}
