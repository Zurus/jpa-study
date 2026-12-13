package com.example.jpalab.service;

import com.example.jpalab.entity.Category;
import com.example.jpalab.repository.CategoryRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Тема 45, кейс 23: отчёт «категория → число товаров» без N+1.
 *
 * Сценарий: метод выводит список категорий с числом товаров в каждой.
 * Сейчас для КАЖДОЙ категории отдельно читается её ленивая коллекция
 * товаров (1 SELECT по категориям + по 1 SELECT на категорию) —
 * классический N+1 при выводе списка.
 *
 * Исправь так, чтобы отчёт собирался одним запросом (например,
 * сгруппированным JPQL-подсчётом), а число товаров для каждой
 * категории оставалось верным.
 */
@Service
public class ScenarioCategoryReportService {

    private final CategoryRepository categoryRepository;

    @PersistenceContext
    private EntityManager em;

    public ScenarioCategoryReportService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> categoryProductCounts() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Category category : categoryRepository.findAll()) {
            // Ленивая коллекция: на каждую категорию — отдельный SELECT товаров.
            result.put(category.getName(), (long) category.getProducts().size());
        }
        return result;
    }
}
