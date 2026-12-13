package com.example.jpalab.repository;

import com.example.jpalab.entity.Case22Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Тема 45, кейс 22: доступ к кошелькам.
 */
public interface Case22WalletRepository extends JpaRepository<Case22Wallet, Long> {
}
