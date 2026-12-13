package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ProductRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Тема 45, кейс 13: динамический фильтр каталога на Specifications.
 *
 * Контракт фильтра: аргумент null означает «не фильтровать по этому
 * полю» — фильтр по этому признаку просто не применяется (всегда верен).
 * Например, {@code filter(null, null)} возвращает весь каталог.
 */
@Service("scenarioSpecFilterService")
public class ScenarioSpecFilterService {

    private final ProductRepository productRepository;

    public ScenarioSpecFilterService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Товары, имя которых начинается с {@code namePrefix} (null — без
     * фильтра по имени) и которые имеют категорию с именем
     * {@code categoryName} (null — без фильтра по категории).
     */
    public List<Product> filter(String namePrefix, String categoryName) {
        Specification<Product> byName = (Root<Product> root,
                                         jakarta.persistence.criteria.CriteriaQuery<?> query,
                                         jakarta.persistence.criteria.CriteriaBuilder cb) ->
                namePrefix == null ? cb.conjunction()
                        : cb.like(root.get("name"), namePrefix);

        Specification<Product> byCategory = (Root<Product> root,
                                             jakarta.persistence.criteria.CriteriaQuery<?> query,
                                             jakarta.persistence.criteria.CriteriaBuilder cb) -> {
            Join<Product, ?> join = root.join("category");
            Predicate predicate = cb.equal(join.get("name"), categoryName);
            return predicate;
        };

        return productRepository.findAll(
                Specification.where(byName).and(byCategory));
    }
}
