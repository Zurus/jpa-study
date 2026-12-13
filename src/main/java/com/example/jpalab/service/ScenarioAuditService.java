package com.example.jpalab.service;

import com.example.jpalab.entity.Case21AuditLog;
import com.example.jpalab.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 21: строка аудита должна жить в отдельной транзакции.
 *
 * Сценарий: {@code adjustStockAndAudit} меняет остаток товара и пишет
 * строку аудита. Основная операция может упасть (валидация, внешний
 * сервис) — и тогда её изменения откатятся. Строка аудита при этом
 * должна СОХРАНИТЬСЯ: она описывает «что пытались сделать» и нужна для
 * аудита даже при сбое. Для этого запись аудита должна выполняться в
 * транзакции с распространением {@code REQUIRES_NEW} (отдельный commit).
 *
 * Метод {@link #writeAudit} объявлен с {@code REQUIRES_NEW}, но вызов
 * внутри класса идёт напрямую (this.writeAudit(...)) — без прокси.
 * Разберись, почему отдельная транзакция не возникает, и исправь так,
 * чтобы строка аудита фиксировалась независимо от судьбы основной
 * операции.
 */
@Service
public class ScenarioAuditService {

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public void adjustStockAndAudit(Long productId, int delta, boolean failMainOperation) {
        Product product = em.find(Product.class, productId);
        product.setStockQuantity(product.getStockQuantity() + delta);

        // Строка аудита — в отдельной транзакции, чтобы пережить откат основной операции.
        writeAudit(product.getName(), delta);

        if (failMainOperation) {
            throw new IllegalStateException("main operation failed (simulated)");
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void writeAudit(String subject, int delta) {
        em.persist(new Case21AuditLog(subject, delta));
    }
}
