package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Тема 45, кейс 52: выборки экспортера каталога.
 */
public interface ScenarioKeysetExportRepository extends JpaRepository<Product, Long> {

    /** Строки с id, строго большим указанного (курсор по id). */
    List<Product> findByIdGreaterThan(Long id, Pageable pageable);
}
