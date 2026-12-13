package com.example.jpalab.service;

import com.example.jpalab.entity.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Тема 45, кейс 35: keyset pagination (поиск-после) по цене.
 *
 * <p>Сценарий: экспорт каталога страницами «дальше по курсору».
 * Курсор — последняя цена предыдущей страницы. Контракт: каждый
 * товар попадает в экспорт ровно ОДИН раз, сколько бы товаров ни
 * делили одну и ту же цену.</p>
 */
@Service("scenarioKeysetCatalogService")
public class ScenarioKeysetCatalogService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Экспортирует товары, имя которых начинается с {@code namePrefix},
     * страницами по {@code pageSize} штук в порядке роста цены.
     */
    @Transactional(readOnly = true)
    public List<Product> exportAll(String namePrefix, int pageSize) {
        List<Product> all = new ArrayList<>();
        BigDecimal lastPrice = null;
        while (true) {
            List<Product> page;
            if (lastPrice == null) {
                page = em.createQuery(
                                "select p from Product p where p.name like :prefix order by p.price asc",
                                Product.class)
                        .setParameter("prefix", namePrefix + "%")
                        .setMaxResults(pageSize)
                        .getResultList();
            } else {
                // Курсор хранит только цену.
                page = em.createQuery(
                                "select p from Product p "
                                        + "where p.name like :prefix and p.price > :last "
                                        + "order by p.price asc",
                                Product.class)
                        .setParameter("prefix", namePrefix + "%")
                        .setParameter("last", lastPrice)
                        .setMaxResults(pageSize)
                        .getResultList();
            }
            if (page.isEmpty()) {
                break;
            }
            all.addAll(page);
            lastPrice = page.get(page.size() - 1).getPrice();
            if (page.size() < pageSize) {
                break;
            }
        }
        return all;
    }
}
