package com.example.jpalab.service;

import com.example.jpalab.dto.ProductReadModel;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioCatalogReadModelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Тема 45, кейс 46: read model каталога.
 *
 * <p>Сценарий: внешний потребитель получает «фотографию» товаров
 * — плоские read model ({@code ProductReadModel}). Контракт:
 * read model строится из сущностей В РАМКАХ открытой сессии:
 * ленивое (LAZY) поле {@code category} (тема 10:
 * fetch-стратегии) разрешимо только внутри транзакции, а за её
 * пределами — {@code LazyInitializationException}. Сейчас сущности
 * загружаются одним (мгновенно завершающимся) вызовом, а
 * «фотография» снимается уже после его завершения.</p>
 */
@Service("scenarioCatalogReadModelService")
public class ScenarioCatalogReadModelService {

    private final ScenarioCatalogReadModelRepository repository;

    public ScenarioCatalogReadModelService(ScenarioCatalogReadModelRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    List<Product> loadProducts(String namePrefix) {
        return repository.findByNameStartingWith(namePrefix);
    }

    /**
     * Возвращает read model товаров, чьё имя начинается с
     * {@code namePrefix}.
     */
    public List<ProductReadModel> readModelsFor(String namePrefix) {
        // Транзакция loadProducts здесь уже завершена.
        List<Product> products = loadProducts(namePrefix);

        List<ProductReadModel> models = new ArrayList<>();
        for (Product product : products) {
            models.add(toModel(product));
        }
        return models;
    }

    private ProductReadModel toModel(Product product) {
        // category — LAZY-прокси: после закрытия сессии его
        // инициализация невозможна.
        String categoryName = product.getCategory() == null ? null : product.getCategory().getName();
        return new ProductReadModel(product.getId(), product.getName(), product.getPrice(), categoryName);
    }
}
