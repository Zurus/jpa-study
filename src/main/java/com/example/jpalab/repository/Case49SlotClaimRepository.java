package com.example.jpalab.repository;

import com.example.jpalab.entity.Case49SlotClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Тема 45, кейс 49: поиск фиксаций слота.
 */
public interface Case49SlotClaimRepository extends JpaRepository<Case49SlotClaim, Long> {

    Optional<Case49SlotClaim> findByClaimKeyAndActive(String claimKey, boolean active);

    List<Case49SlotClaim> findByClaimKey(String claimKey);
}
