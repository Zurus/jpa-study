package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 30: merge возвращает управляемую копию — используй её.
 *
 * Сценарий: товар уже «живёт» на клиенте в откреплённом (detached) виде
 * (его загрузила {@link #load} в завершённой транзакции). Метод
 * {@link #applyStockUpdates} должен применить к нему два последовательных
 * обновления остатка — итоговое значение в БД должно стать ПОСЛЕДНИМ
 * указанным ({@code finalStock}).
 *
 * Проблема: {@code em.merge(detached)} копирует состояние в управляемую
 * сущность и возвращает ЕЁ, а не изменяет переданный detached-объект.
 * Код игнорирует возвращаемую копию и продолжает править исходный
 * detached-объект — последнее обновление теряется, в БД остаётся
 * промежуточное значение.
 *
 * Исправь так, чтобы в БД оказался итоговый (последний) остаток.
 */
@Service
public class ScenarioProductMergeService {

    @PersistenceContext
    private EntityManager em;

    private final ProductRepository productRepository;

    public ScenarioProductMergeService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /** Загружает товар в отдельной (мгновенно завершающейся) транзакции. */
    @Transactional(readOnly = true)
    public Product load(Long id) {
        return productRepository.findById(id).orElseThrow();
    }

    @Transactional
    public void applyStockUpdates(Product detached, int firstStock, int finalStock) {
        detached.setStockQuantity(firstStock);
        em.merge(detached); // управляемая копия с firstStock; возвращаемое значение пропущено
        detached.setStockQuantity(finalStock); // правим исходный detached-объект -> теряется
    }
}
