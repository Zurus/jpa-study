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
 * Тема 45, кейс 49: фиксация слота (claim).
 *
 * <p>Контракт: по ключу слота может быть не более ОДНОЙ АКТИВНОЙ
 * фиксации; неактивные строки — история (их может быть много,
 * тема 38: уникальность «среди активных»). UNIQUE-индекс по
 * {@code claim_key} в БД НЕ имеет фильтра — он покрывает все
 * физические строки таблицы, включая неактивные (факт темы 38:
 * ограничения не знают про состояние строки).</p>
 */
@Entity
@Table(name = "case49_slot_claims")
@Getter
@Setter
@NoArgsConstructor
public class Case49SlotClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_key", nullable = false, unique = true)
    private String claimKey;

    @Column(nullable = false)
    private boolean active;

    public Case49SlotClaim(String claimKey, boolean active) {
        this.claimKey = claimKey;
        this.active = active;
    }
}
