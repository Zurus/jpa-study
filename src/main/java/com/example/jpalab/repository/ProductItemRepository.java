package com.example.jpalab.repository;

import com.example.jpalab.entity.ProductItem;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Тема 36 (Collection synchronization from DTO): репозиторий элементов
 * Product.items. Инфраструктура — без решений: логика синхронизации
 * выполняется в сервисе студента (ProductItemsSyncService).
 */
public interface ProductItemRepository extends JpaRepository<ProductItem, Long> {
}
