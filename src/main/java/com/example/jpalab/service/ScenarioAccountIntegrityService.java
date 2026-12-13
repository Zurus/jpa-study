package com.example.jpalab.service;

import com.example.jpalab.entity.Case48Account;
import com.example.jpalab.repository.Case48AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 48: открытие расчётного счёта.
 *
 * <p>Сценарий: номер счёта — уникальное бизнес-значение.
 * Сервис проверяет занятость номера перед созданием (тема 12:
 * Bean Validation и ограничения; тема 38: уникальные
 * ограничения). Контракт: дубликат номера должен отклоняться
 * НАДЁЖНО — в том числе, когда запись появляется в таблице
 * «мимо» сервиса (прямой SQL, параллельный процесс).</p>
 */
@Service("scenarioAccountIntegrityService")
public class ScenarioAccountIntegrityService {

    private final Case48AccountRepository repository;

    public ScenarioAccountIntegrityService(Case48AccountRepository repository) {
        this.repository = repository;
    }

    /**
     * Открывает счёт с номером {@code number}.
     *
     * @throws IllegalStateException если счёт с таким номером
     *                               уже существует
     */
    @Transactional
    public Long openAccount(String number, BigDecimal initialBalance) {
        Case48Account existing = repository.findByAccountNumber(number).orElse(null);
        if (existing != null) {
            throw new IllegalStateException("счёт уже существует: " + number);
        }
        return repository.save(new Case48Account(number, initialBalance)).getId();
    }
}
