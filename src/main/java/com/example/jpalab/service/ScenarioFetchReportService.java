package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioFetchReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Тема 45, кейс 17: отчёт «товар и его категория» по партии.
 *
 * Строки отчёта: имя товара и имя его категории (у товара без
 * категории — null). Мониторинг требует, чтобы вся партия (N товаров)
 * собиралась одним prepared statement, а не 1 + N.
 */
@Service("scenarioFetchReportService")
public class ScenarioFetchReportService {

    /** Строка плоского отчёта. */
    public record ProductRow(String name, String categoryName) {
    }

    private final ScenarioFetchReportRepository scenarioFetchReportRepository;

    public ScenarioFetchReportService(ScenarioFetchReportRepository scenarioFetchReportRepository) {
        this.scenarioFetchReportRepository = scenarioFetchReportRepository;
    }

    /**
     * Отчёт по партии товаров с именем, начинающимся на {@code namePrefix}.
     */
    @Transactional(readOnly = true)
    public List<ProductRow> report(String namePrefix) {
        List<Product> products =
                scenarioFetchReportRepository.findBatchByNameStartingWith(namePrefix);
        return products.stream()
                .map(p -> new ProductRow(p.getName(),
                        p.getCategory() == null ? null : p.getCategory().getName()))
                .toList();
    }
}
