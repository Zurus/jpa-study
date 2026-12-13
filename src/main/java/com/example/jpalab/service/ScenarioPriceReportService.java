package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioPriceReportRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Тема 45, кейс 45: экспорт каталога по фильтрам страницами.
 *
 * <p>Сценарий: отчёт «все товары с ценой не ниже {@code minPrice}»
 * читается страницами по {@code PageRequest} (темы 07/08:
 * фильтрация + постраничная выборка; тема 35: неустойчивый
 * порядок сортировки). Контракт: каждый товар попадает в экспорт
 * ровно ОДИН раз, сколько бы товаров ни делили одну и ту же цену
 * (ключ сортировки). Сейчас «дедупликация по ключу сортировки»
 * выбрасывает из экспорта всех, кто делит цену с чужим товаром.</p>
 */
@Service("scenarioPriceReportService")
public class ScenarioPriceReportService {

    private final ScenarioPriceReportRepository repository;

    public ScenarioPriceReportService(ScenarioPriceReportRepository repository) {
        this.repository = repository;
    }

    /**
     * Экспортирует все товары с ценой не ниже {@code minPrice},
     * обходя их страницами по {@code pageSize}.
     *
     * @return все подходящие товары, каждый ровно один раз
     */
    public List<Product> exportPricesAtLeast(BigDecimal minPrice, int pageSize) {
        List<Product> all = new ArrayList<>();
        int page = 0;
        while (true) {
            Page<Product> pageResult = repository.findByPriceGreaterThanEqual(
                    minPrice, PageRequest.of(page, pageSize, Sort.by("price").ascending()));
            if (!pageResult.hasContent()) {
                break;
            }
            all.addAll(pageResult.getContent());
            if (!pageResult.hasNext()) {
                break;
            }
            page++;
        }

        // «Убираем дубликаты, которые появляются из-за неустойчивого
        // порядка сортировки»: товар, чья цена равна ключу сортировки
        // другой строки, считается дубликатом и выбрасывается.
        // Баг: цена — не идентификатор товара; по ключу сортировки
        // дедуплицировать экспорт нельзя.
        Map<BigDecimal, Product> byPrice = new LinkedHashMap<>();
        for (Product product : all) {
            byPrice.put(product.getPrice(), product);
        }
        return new ArrayList<>(byPrice.values());
    }
}
