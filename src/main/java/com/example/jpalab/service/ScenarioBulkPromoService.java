package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Тема 45, кейс 33: bulk operations и persistence context.
 *
 * <p>Сценарий: акция по списку товаров — остаток поднимается
 * bulk-обновлением одним запросом (быстрый путь), а цена меняется
 «через» тех же сущностей. Итог: и остаток (10 + 5 = 15), и цена
 (10.00 × 1.10 = 11.00) должны оказаться в БД.</p>
 */
@Service("scenarioBulkPromoService")
public class ScenarioBulkPromoService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Применяет акцию: {@code stockDelta} к остатку (bulk, одним
     * запросом) и множитель к цене (через управляемые сущности).
     */
    @Transactional
    public void applyPromo(List<Long> productIds, int stockDelta, BigDecimal priceMultiplier) {
        // Предзагрузка товаров (дальше меняем цену «через» них).
        List<Product> products = productIds.stream()
                .map(id -> em.find(Product.class, id))
                .toList();

        // Быстрый путь: остаток всей партией одним bulk-обновлением.
        em.createQuery("update Product p set p.stockQuantity = p.stockQuantity + :delta where p.id in :ids", Product.class)
                .setParameter("delta", stockDelta)
                .setParameter("ids", productIds)
                .executeUpdate();

        // Цена — через уже управляемые сущности.
        for (Product product : products) {
            product.setPrice(product.getPrice().multiply(priceMultiplier));
        }
    }
}
