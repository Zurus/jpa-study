package com.example.jpalab.service;

import com.example.jpalab.dto.ProductItemDto;
import com.example.jpalab.dto.ProductItemsSyncResult;
import com.example.jpalab.entity.Product;
import com.example.jpalab.entity.ProductItem;
import com.example.jpalab.repository.ProductItemRepository;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Тема 45, кейс 53: синхронизация коллекции {@code Product.items}
 * с «желаемым» состоянием, присланным френтом (список DTO).
 *
 * <p>Контракт: DTO без id — создать; DTO с id — обновить, только
 * если элемент принадлежит синхронизируемому товару; чужой
 * (другого товара) или несуществующий id — проигнорировать
 * (строку не трогать); элемент, отсутствующий в списке, — удалить
 * (orphanRemoval).</p>
 */
@Service("scenarioItemReassignService")
public class ScenarioItemReassignService {

    private final ProductRepository productRepository;
    private final ProductItemRepository productItemRepository;

    public ScenarioItemReassignService(ProductRepository productRepository,
                                       ProductItemRepository productItemRepository) {
        this.productRepository = productRepository;
        this.productItemRepository = productItemRepository;
    }

    /**
     * Синхронизирует {@code Product.items} товара {@code productId}
     * со входным списком DTO.
     */
    @Transactional
    public ProductItemsSyncResult syncItems(Long productId, List<ProductItemDto> dtos) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalStateException("нет товара: " + productId));

        int created = 0;
        int updated = 0;
        int deleted = 0;
        int ignored = 0;
        List<Long> wanted = new ArrayList<>();

        for (ProductItemDto dto : dtos) {
            if (dto.id() == null) {
                ProductItem item = new ProductItem();
                item.setName(dto.name());
                item.setProduct(product);
                product.getItems().add(item);
                created++;
                continue;
            }
            ProductItem item = productItemRepository.findById(dto.id()).orElse(null);
            if (item == null) {
                ignored++;
                continue;
            }
            // Баг: id из DTO применяется без проверки принадлежности:
            // «чужой» элемент другого товара переименовывается и
            // ПЕРЕВОДИТСЯ к синхронизируемому товару (FK меняется).
            item.setName(dto.name());
            item.setProduct(product);
            product.getItems().add(item);
            wanted.add(item.getId());
            updated++;
        }

        // «Лишние» элементы (их нет в желаемом состоянии) — удаляем.
        List<ProductItem> orphans = product.getItems().stream()
                .filter(i -> i.getId() != null && !wanted.contains(i.getId()))
                .toList();
        for (ProductItem item : orphans) {
            product.getItems().remove(item);
            deleted++;
        }

        return new ProductItemsSyncResult(created, updated, deleted, ignored);
    }
}
