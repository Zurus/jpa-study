package com.example.jpalab.repository;

import com.example.jpalab.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Тема 41 (Идемпотентные операции БД): поиск заказа по idempotency key
     * создания (UNIQUE-колонке client_order_id). Готовый derived-запрос —
     * инфраструктура get-or-create (задание 02); сама идемпотентная логика —
     * артефакт студента (IdempotentOperationsService).
     */
    Optional<Order> findByClientOrderId(String clientOrderId);
}
