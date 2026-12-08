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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Тема 38, задание 09 (Soft delete и уникальные ограничения):
 * подписка пользователя.
 *
 * <p>Колонка {@code user_id} — внешний ключ с UNIQUE-ограничением:
 * у одного пользователя не более одной подписки («уникальный
 * внешний ключ»).</p>
 */
@Entity
@Table(name = "user_subscriptions")
@Getter
@Setter
@NoArgsConstructor
public class UserSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "plan", nullable = false, length = 16)
    private String plan;

    public UserSubscription(User user, String plan) {
        this.user = user;
        this.plan = plan;
    }
}
