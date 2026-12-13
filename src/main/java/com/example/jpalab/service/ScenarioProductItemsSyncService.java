package com.example.jpalab.service;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Тема 45, кейс 36: collection synchronization from DTO.
 *
 * <p>Сценарий: фронт присылает «желаемое» содержимое коллекции
 * {@code Product.items} (список {@link ProductItemDto}).
 * {@code id == null} — создать элемент; {@code id != null} —
 * обновить существующий, при условии, что элемент принадлежит
 * синхронизируемому товару (чужой/несуществующий id — не применять).</p>
 */
@Service("scenarioProductItemsSyncService")
public class ScenarioProductItemsSyncService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Синхронизирует {@code Product.items} товара с id {@code productId}
     * со списком присланных DTO.
     */
    @Transactional
    public void sync(Long productId, List<ProductItemDto> dtos) {
        Product product = em.find(Product.class, productId);
        if (product == null) {
            throw new IllegalStateException("нет товара: " + productId);
        }
        for (ProductItemDto dto : dtos) {
            if (dto.id() != null) {
                ProductItem item = em.find(ProductItem.class, dto.id());
                if (item != null) {
                    // Элемент обновляем по id из DTO.
                    item.setName(dto.name());
                }
            } else {
                ProductItem item = new ProductItem();
                item.setName(dto.name());
                item.setProduct(product);
                product.getItems().add(item);
            }
        }
    }
}
