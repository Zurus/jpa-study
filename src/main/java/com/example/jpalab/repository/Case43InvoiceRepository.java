package com.example.jpalab.repository;

import com.example.jpalab.entity.Case43Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Тема 45, кейс 43: репозиторий агрегата счёта.
 */
public interface Case43InvoiceRepository extends JpaRepository<Case43Invoice, Long> {
}
