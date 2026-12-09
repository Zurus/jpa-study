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
 * Тема 39, задание 10 (ловушка): «побочный эффект» операции — запись
 * внешнего журнала (оплата, уведомление, отчёт), фиксируемая в
 * собственном commit'е отдельно от основной транзакции.
 *
 * <p>{@code product_id} — обычное {@code Long} без JPA-ассоциации:
 * журнал «помнит» товар, но не ссылается на него внешним ключом —
 * побочный эффект зафиксирован независимо и НЕ откатывается вместе
 * с основной транзакцией (в этом и состоит опасность наивного retry).</p>
 */
@Entity
@Table(name = "operation_logs")
@Getter
@Setter
@NoArgsConstructor
public class OperationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "kind", nullable = false, length = 32)
    private String kind;

    @Column(name = "amount", nullable = false)
    private int amount;

    public OperationLog(Long productId, String kind, int amount) {
        this.productId = productId;
        this.kind = kind;
        this.amount = amount;
    }
}
