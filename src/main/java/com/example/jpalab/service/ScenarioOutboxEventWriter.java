package com.example.jpalab.service;

import com.example.jpalab.entity.OutboxEvent;
import com.example.jpalab.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 42: запись события в outbox-журнал.
 *
 * <p>Сценарий: сервис создаёт заказ и «публикует» событие
 * ORDER_CREATED в outbox-журнал (тема 42). Контракт
 * transactional outbox: событие и бизнес-данные либо
 * коммитятся ВМЕСТЕ, либо откатываются ВМЕСТЕ. Сейчас запись
 * события выполняется в отдельной вложенной транзакции, которая
 * коммитится сразу — до того, как внешняя операция завершилась.</p>
 */
@Service("scenarioOutboxEventWriter")
public class ScenarioOutboxEventWriter {

    private final OutboxEventRepository outboxEventRepository;

    public ScenarioOutboxEventWriter(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    /**
     * Записывает событие ORDER_CREATED в outbox-журнал.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void publishOrderCreated(String eventId, Long orderId, String payload) {
        outboxEventRepository.save(new OutboxEvent(
                eventId, "ORDER_CREATED", orderId, payload, "PENDING"));
    }
}
