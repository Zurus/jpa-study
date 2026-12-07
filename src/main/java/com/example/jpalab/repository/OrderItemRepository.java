package com.example.jpalab.repository;

import com.example.jpalab.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Тема 37 (Aggregate consistency: Order и OrderItems): пустая
 * инфраструктура (без решений). Изменения элементов в теме 37 идут
 * через управляемую коллекцию Order.items (orphanRemoval), а не через
 * deleteById этого репозитория.
 */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
}
