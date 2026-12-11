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

import java.time.LocalDateTime;

/**
 * Тема 42 (Transactional outbox): запись outbox-журнала. Событие
 * сохраняется в ОДНОЙ транзакции с бизнес-данными (задание 01) и
 * доставляется (обрабатывается) асинхронно из этого журнала —
 * «гарантированная доставка» строится на том, что событие не может
 * потеряться: оно либо закоммичено вместе с бизнес-операцией, либо
 * откатилось вместе с ней.
 *
 * <p>{@code event_id} — идентификатор события (UNIQUE NOT NULL):
 * дедупликация при повторной доставке (задания 04–05) и поиск
 * записи (задания 06–09). {@code aggregate_id} — обычное
 * {@code Long} без JPA-ассоциации/FK (как {@code OperationLog.productId}
 * темы 39): outbox «помнит» агрегат, но не ссылается на него
 * внешним ключом — бизнес-строку можно удалить/откатить, не трогая
 * схему журнала. {@code status}: PENDING -> PROCESSED (переход —
 * артефакт студента, задание 06).</p>
 */
@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", unique = true, nullable = false, length = 64)
    private String eventId;

    @Column(name = "type", nullable = false, length = 64)
    private String type;

    @Column(name = "aggregate_id", nullable = false)
    private Long aggregateId;

    @Column(name = "payload", length = 512)
    private String payload;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    public OutboxEvent(String eventId, String type, Long aggregateId,
                       String payload, String status) {
        this.eventId = eventId;
        this.type = type;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.status = status;
    }
}
