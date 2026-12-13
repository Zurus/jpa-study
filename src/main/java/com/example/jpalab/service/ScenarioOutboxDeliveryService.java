package com.example.jpalab.service;

import com.example.jpalab.entity.OutboxEvent;
import com.example.jpalab.entity.OperationLog;
import com.example.jpalab.repository.OperationLogRepository;
import com.example.jpalab.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Тема 45, кейс 59: доставка outbox-событий.
 *
 * <p>Доставка — at-least-once: запись может быть доставлена
 * ДВАЖДЫ (кэша нет, поллингер перезапустили, подтверждение
 * потеряли). Побочный эффект доставки (запись в журнал
 * {@code operation_logs}) обязан применяться ровно ОДИН раз:
 * повторная доставка уже доставленного события — no-op.</p>
 */
@Service("scenarioOutboxDeliveryService")
public class ScenarioOutboxDeliveryService {

    private final OutboxEventRepository outboxEventRepository;
    private final OperationLogRepository operationLogRepository;

    public ScenarioOutboxDeliveryService(OutboxEventRepository outboxEventRepository,
                                         OperationLogRepository operationLogRepository) {
        this.outboxEventRepository = outboxEventRepository;
        this.operationLogRepository = operationLogRepository;
    }

    /**
     * «Доставляет» событие по {@code eventId}: применяет побочный
     * эффект (строка журнала) и помечает запись PROCESSED.
     *
     * @return true — событие доставлено;
     *         false — уже доставлено (повторная доставка, no-op)
     */
    @Transactional
    public boolean deliver(String eventId) {
        OutboxEvent event = outboxEventRepository.findByEventId(eventId)
                .orElseThrow(() -> new IllegalStateException("нет события: " + eventId));
        // Баг: статус записи не проверяется — повторная доставка
        // уже доставленного события применяет побочный эффект
        // повторно (дубль строки в журнале).
        operationLogRepository.save(new OperationLog(
                event.getAggregateId(), "DELIVERED:" + event.getType(), 1));
        event.setStatus("PROCESSED");
        event.setProcessedAt(LocalDateTime.now());
        outboxEventRepository.save(event);
        return true;
    }
}
