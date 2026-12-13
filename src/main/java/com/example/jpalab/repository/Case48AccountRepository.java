package com.example.jpalab.repository;

import com.example.jpalab.entity.Case48Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Тема 45, кейс 48: поиск счёта по номеру.
 */
public interface Case48AccountRepository extends JpaRepository<Case48Account, Long> {

    Optional<Case48Account> findByAccountNumber(String accountNumber);
}
