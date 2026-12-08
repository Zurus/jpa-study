package com.example.jpalab.repository;

import com.example.jpalab.entity.UserSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Тема 38, задание 09 (Soft delete и уникальные ограничения):
 * репозиторий подписок. Инфраструктура, без решений.
 */
public interface UserSubscriptionRepository extends JpaRepository<UserSubscription, Long> {

    List<UserSubscription> findByUserId(Long userId);
}
