package com.example.jpalab.repository;

import com.example.jpalab.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Тема 39 (Optimistic retry и идемпотентность): репозиторий записей
 * идемпотентности. Инфраструктура, без решений.
 */
public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord> findByKey(String key);
}
