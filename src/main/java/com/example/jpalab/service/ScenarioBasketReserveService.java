package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.ScenarioBasketReserveRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Тема 45, кейс 57: резервирование остатка «корзиной» —
 * несколькими товарами за одну операцию.
 *
 * <p>Контракт all-or-nothing: либо остатки списаны по ВСЕМ
 * строкам корзины, либо ни по одной. Если по любой строке
 * остатка не хватает, резерв вежливо отклоняется (false) —
 * списания по уже проверенным строкам обязаны «не состояться».</p>
 */
@Service("scenarioBasketReserveService")
public class ScenarioBasketReserveService {

    /** Запрос на одну строку корзины. */
    public record ReserveRequest(String name, int quantity) {
    }

    private final ScenarioBasketReserveRepository repository;

    public ScenarioBasketReserveService(ScenarioBasketReserveRepository repository) {
        this.repository = repository;
    }

    /**
     * Резервирует остатки по всем строкам {@code requests}.
     *
     * @return true, если списано по всем строкам;
     *         false, если по какой-то строке остатка не хватило
     */
    public boolean reserveBasket(List<ReserveRequest> requests) {
        // Баг: транзакционной границы нет — каждая строка
        // «резервируется» в своём авто-коммите. Когда у более
        // поздней строки не хватает остатка, уже записанные
        // списания не откатываются: корзина резервируется
        // ЧАСТИЧНО.
        for (ReserveRequest request : requests) {
            Product product = repository.findByName(request.name())
                    .orElseThrow(() -> new IllegalStateException("нет товара: " + request.name()));
            if (product.getStockQuantity() < request.quantity()) {
                return false;
            }
            product.setStockQuantity(product.getStockQuantity() - request.quantity());
            repository.save(product); // собственный коммит — не отменить
        }
        return true;
    }
}
