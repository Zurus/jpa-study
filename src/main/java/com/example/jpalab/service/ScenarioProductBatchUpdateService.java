package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioProductBatchUpdateRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Тема 45, кейс 44: пакетное обновление цен.
 *
 * <p>Сценарий: прайс-лист приходит пакетом строк
 * {@code (name, price)}, и пакет обязан применяться как единое
 * целое: либо все строки применены, либо ни одной (тема 44:
 * batch update с частичным сбоем). Сейчас «плохая» строка
 * (товара нет) проглатывается, и остальные строки пакета
 * коммитится без неё — частичное применение.</p>
 */
@Service("scenarioProductBatchUpdateService")
public class ScenarioProductBatchUpdateService {

    /**
     * Строка прайс-листа: имя товара и новая цена.
     */
    public record PriceRow(String name, BigDecimal price) {
    }

    private final ScenarioProductBatchUpdateRepository repository;
    private final EntityManager em;

    public ScenarioProductBatchUpdateService(ScenarioProductBatchUpdateRepository repository,
                                             EntityManager em) {
        this.repository = repository;
        this.em = em;
    }

    /**
     * Применяет пакет цен атомарно.
     *
     * @return количество применённых строк
     * @throws IllegalArgumentException если в пакете строка на
     *                                  несуществующий товар
     */
    @Transactional
    public int applyPrices(List<PriceRow> rows) {
        int updated = 0;
        for (PriceRow row : rows) {
            try {
                Product product = repository.findByName(row.name())
                        .orElseThrow(() -> new IllegalArgumentException("нет товара: " + row.name()));
                product.setPrice(row.price());
                repository.save(product);
                em.flush();
                updated++;
            } catch (Exception e) {
                // «Пропустим плохую строку и продолжим пакет».
                // Баг: сбой одной строки не откатывает весь пакет.
            }
        }
        return updated;
    }
}
