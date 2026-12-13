package com.example.jpalab.repository;

import com.example.jpalab.entity.Case21AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Тема 45, кейс 21: доступ к журналу аудита.
 */
public interface Case21AuditLogRepository extends JpaRepository<Case21AuditLog, Long> {

    long countBySubject(String subject);
}
