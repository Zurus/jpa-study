package com.example.jpalab.repository;

import com.example.jpalab.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Тема 38 (Soft delete и уникальные ограничения): репозиторий
 * пользователей.
 *
 * <p>Обычные finder-методы без фильтра по флагу: на сущности {@code User}
 * нет {@code @Where}, поэтому {@code findByEmail}/{@code findByUsername}
 * видят ВСЕ физические строки — и активные, и логически удалённые.
 * Фильтрация «только активные» — ответственность сервиса студента.</p>
 */
public interface UserRepository extends JpaRepository<User, Long> {

    List<User> findByEmail(String email);

    List<User> findByUsername(String username);
}
