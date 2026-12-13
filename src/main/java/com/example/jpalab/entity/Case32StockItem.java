package com.example.jpalab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 32: строка складского остатка
 * (инфраструктура кейса, не влияет на другие темы).
 */
@Entity
@Table(name = "case32_stock_item")
@Getter
@Setter
@NoArgsConstructor
public class Case32StockItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String name;

    private int quantity;

    public Case32StockItem(String name, int quantity) {
        this.name = name;
        this.quantity = quantity;
    }
}
