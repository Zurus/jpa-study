package com.example.jpalab.repository;

import com.example.jpalab.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Тема 42 (Transactional outbox): инфраструктура outbox-журнала,
 * без решений.
 *
 * <p>{@code findByStatus} — базовая выборка строк в состоянии status
 * (для обработчика — статус PENDING); порядок результата —
 * БЕЗORDER BY. Обработка «по порядку создания» (задание 09) требует
 * собственного упорядоченного запроса студента.</p>
 */
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    Optional<OutboxEvent> findByEventId(String eventId);

    List<OutboxEvent> findByStatus(String status);
}
