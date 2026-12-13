package com.example.jpalab.repository;

import com.example.jpalab.entity.Product;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 34: реализация фрагмента.
 *
 * <p>Spring Data создаёт экземпляр класса-реализации сам
 * (по конвенции {@code <Base>Impl}) и снабжает его зависимостями
 * ТОЛЬКО если они объявлены соответствующими аннотациями.</p>
 */
public class ScenarioStockValueRepositoryCustomImpl implements ScenarioStockValueRepositoryCustom {

    // Ошибка: «голое» поле без аннотации — Spring Data не подставит
    // сюда EntityManager, поле остаётся null.
    private jakarta.persistence.EntityManager em;

    @Override
    public BigDecimal totalStockValue(String namePrefix, int minStock) {
        return em.createQuery(
                        "select sum(p.price * p.stockQuantity) from Product p "
                                + "where p.name like :prefix and p.stockQuantity >= :min",
                        BigDecimal.class)
                .setParameter("prefix", namePrefix + "%")
                .setParameter("min", minStock)
                .getSingleResult();
    }
}
