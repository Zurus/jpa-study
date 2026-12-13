package com.example.jpalab.service;

import com.example.jpalab.repository.ScenarioProductReportRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Тема 45, кейс 10: отчёт по категориям товаров.
 *
 * Метод работает вне долгоживущей транзакции: запрос отдаёт строки,
 * а значения отчёта собираются сразу после возврата запроса.
 */
@Service("scenarioProductReportService")
public class ScenarioProductReportService {

    private final ScenarioProductReportRepository scenarioProductReportRepository;

    public ScenarioProductReportService(ScenarioProductReportRepository scenarioProductReportRepository) {
        this.scenarioProductReportRepository = scenarioProductReportRepository;
    }

    /**
     * Имена категорий для товаров с указанным префиксом имени — по строкам
     * отчёта. У товара без категории в отчёте null.
     */
    public List<String> categoryNamesOfProducts(String prefix) {
        List<ScenarioProductReportRepository.ProductCategoryRow> rows =
                scenarioProductReportRepository.findProductCategoryRows(prefix);
        return rows.stream()
                .map(row -> row.getCategory().getName())
                .toList();
    }
}
