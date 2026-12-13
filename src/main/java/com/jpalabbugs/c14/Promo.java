package com.jpalabbugs.c14;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 45, кейс 14: акция каталога.
 *
 * Цена акции — вложенный (embedded) тип {@code Money}: колонки
 * {@code amount} и {@code currency} живут в таблице {@code case14_promo}.
 */
@Entity
@Table(name = "case14_promo")
@Getter
@Setter
@NoArgsConstructor
public class Promo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column
    private Money price;

    public Promo(String name, Money price) {
        this.name = name;
        this.price = price;
    }
}
