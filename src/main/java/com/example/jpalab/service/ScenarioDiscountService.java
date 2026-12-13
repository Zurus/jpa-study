package com.example.jpalab.service;

import com.example.jpalab.entity.OperationLog;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.IdempotencyRecordRepository;
import com.example.jpalab.repository.OperationLogRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 39: optimistic retry и идемпотентность.
 *
 * <p>Сценарий: разовая скидка на товар. Клиент не получил ответ
 * (таймаут, версионный конфликт) и повторяет запрос с тем же
 * idempotency-ключом. Контракт: операция идемпотентна по ключу —
 * повторный вызов с тем же ключом НЕ применяет скидку повторно и НЕ
 * дублирует запись журнала ({@code operation_logs}). Инфраструктура
 * для контроля — таблица {@code idempotency_records}
 * (UNIQUE по {@code op_key}).</p>
 */
@Service("scenarioDiscountService")
public class ScenarioDiscountService {

    @PersistenceContext
    private EntityManager em;

    private final OperationLogRepository operationLogRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;

    public ScenarioDiscountService(OperationLogRepository operationLogRepository,
                                   IdempotencyRecordRepository idempotencyRecordRepository) {
        this.operationLogRepository = operationLogRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
    }

    /**
     * Применяет скидку {@code percent} товару {@code productId}.
     * Повторный вызов с тем же {@code idempotencyKey} — no-op.
     */
    @Transactional
    public void applyDiscount(String idempotencyKey, Long productId, int percent) {
        Product product = em.find(Product.class, productId);
        if (product == null) {
            throw new IllegalStateException("нет товара: " + productId);
        }
        BigDecimal factor = BigDecimal.valueOf(100 - percent).movePointLeft(2);
        product.setPrice(product.getPrice().multiply(factor));

        // «Побочный эффект» — запись журнала операции.
        operationLogRepository.save(new OperationLog(productId, "DISCOUNT", percent));
    }
}
