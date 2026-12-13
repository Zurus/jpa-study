package com.example.jpalab.service;

import com.example.jpalab.entity.Case22Wallet;
import com.example.jpalab.repository.Case22WalletRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 22: перевод между кошельками должен быть атомарным.
 *
 * Сценарий: {@code transfer} списывает сумму с одного кошелька и
 * зачисляет её на другой. После списания выполняется контроль
 * (баланс списываемого кошелька не должен уйти в минус). Если контроль
 * не прошёл — перевод отменяется.
 *
 * Проблема: метод не обёрнут в транзакцию. Каждая запись
 * {@code repository.save(...)} фиксируется своей собственной
 * (авто-)транзакцией, поэтому при отказе на этапе контроля списание уже
 * закоммичено, а зачисления не происходит: деньги «исчезают».
 * Найди баг и сделай перевод атомарным: либо обе записи, либо ни одной.
 */
@Service
public class ScenarioWalletTransferService {

    private final Case22WalletRepository walletRepository;

    public ScenarioWalletTransferService(Case22WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public void transfer(Long fromId, Long toId, BigDecimal amount) {
        Case22Wallet from = walletRepository.findById(fromId).orElseThrow();
        Case22Wallet to = walletRepository.findById(toId).orElseThrow();

        from.setBalance(from.getBalance().subtract(amount));
        walletRepository.save(from);

        // Контроль после списания: списываемый кошелёк не должен уйти в минус.
        if (from.getBalance().signum() < 0) {
            throw new IllegalStateException("overdraft: transfer rejected");
        }

        to.setBalance(to.getBalance().add(amount));
        walletRepository.save(to);
    }
}
