package com.example.jpalab.repository;

import com.example.jpalab.entity.Case32StockItem;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Тема 45, кейс 32: репозиторий строк складского остатка.
 */
public interface Case32StockItemRepository extends JpaRepository<Case32StockItem, Long> {
}
