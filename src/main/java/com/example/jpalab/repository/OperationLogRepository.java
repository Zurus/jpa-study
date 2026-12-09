package com.example.jpalab.repository;

import com.example.jpalab.entity.OperationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Тема 39, задание 10 (ловушка): репозиторий журнала побочных эффектов.
 * Инфраструктура, без решений.
 */
public interface OperationLogRepository extends JpaRepository<OperationLog, Long> {

    List<OperationLog> findByProductId(Long productId);
}
