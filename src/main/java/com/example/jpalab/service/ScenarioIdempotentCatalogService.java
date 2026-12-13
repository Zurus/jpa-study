package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioIdempotentCatalogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 41: идемпотентная операция с повторным вызовом.
 *
 * <p>Сценарий: интеграционный фид товаров присылает товары по
 * {@code externalSku} — UNIQUE-колонке-идентификатору (тема 41).
 * Контракт {@code upsertByExternalSku}: повторный вызов с тем же
 * {@code externalSku} обязан вернуть УЖЕ существующий товар —
 * без дубликата и без падения. Сейчас повторный вызов создаёт
 * новую строку.</p>
 */
@Service("scenarioIdempotentCatalogService")
public class ScenarioIdempotentCatalogService {

    private final ScenarioIdempotentCatalogRepository repository;

    public ScenarioIdempotentCatalogService(ScenarioIdempotentCatalogRepository repository) {
        this.repository = repository;
    }

    /**
     * Создаёт товар по {@code externalSku} или возвращает уже
     * существующий товар с таким ключом.
     *
     * @return id товара (того же, что и при первом вызове с этим ключом)
     */
    @Transactional
    public Long upsertByExternalSku(String externalSku, String name, BigDecimal price) {
        // Баг: операция не идемпотентна — каждый вызов создаёт новую строку.
        Product product = Product.builder()
                .name(name)
                .price(price)
                .externalSku(externalSku)
                .stockQuantity(0)
                .build();
        return repository.save(product).getId();
    }
}
