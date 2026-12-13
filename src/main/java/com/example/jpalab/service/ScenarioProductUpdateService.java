package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;

/**
 * Тема 45, кейс 28: dirty checking работает только для managed-сущностей.
 *
 * Сценарий: метод обновляет остаток товара. Автор кода полагался на
 * «грязную проверку» (dirty checking): загрузил сущность, изменил поле и
 * считал, что Hibernate сам зафиксирует изменение при commit.
 *
 * Проблема: {@code findById} выполняется в своей транзакции и возвращает
 * уже ОТКРЕПЛЁННУЮ (detached) сущность; метода не обёрнут в транзакцию,
 * то есть в текущем контексте персистентности сущность не управляется.
 * Изменение detached-объекта Hibernate не видит — оно молча теряется.
 *
 * Исправь так, чтобы обновление остатка реально сохранялось (управляемая
 * сущность в открытой транзакции либо явная запись).
 */
@Service
public class ScenarioProductUpdateService {

    private final ProductRepository productRepository;

    public ScenarioProductUpdateService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void updateStock(Long id, int newStock) {
        Product product = productRepository.findById(id).orElseThrow(); // своя tx -> detached
        product.setStockQuantity(newStock);
        // Ожидание: dirty checking сам зафиксирует изменение. Но сущность detached —
        // изменение не сохраняется.
    }
}
