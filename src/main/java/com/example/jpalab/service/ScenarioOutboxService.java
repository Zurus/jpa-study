package com.example.jpalab.service;

import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ScenarioOutboxProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Тема 45, кейс 42: создание заказа с публикацией события в outbox.
 *
 * <p>Сценарий: одна операция «заказ + событие ORDER_CREATED в
 * outbox-журнале» (тема 42). Если после публикации события
 * проверка остатка не проходит и операция откатывается, событие
 * ОБЯЗАНО откатиться вместе с ней: «сиротское» событие,
 * коммитнутое без своего заказа, не допустимо.</p>
 */
@Service("scenarioOutboxService")
public class ScenarioOutboxService {

    private final ScenarioOutboxProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ScenarioOutboxEventWriter eventWriter;

    public ScenarioOutboxService(ScenarioOutboxProductRepository productRepository,
                                 OrderRepository orderRepository,
                                 ScenarioOutboxEventWriter eventWriter) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.eventWriter = eventWriter;
    }

    /**
     * Создаёт заказ на {@code quantity} штук товара и публикует
     * событие ORDER_CREATED с ключом {@code eventId} в outbox.
     *
     * @throws IllegalStateException если остатка товара не хватает
     */
    @Transactional
    public Long createOrderAndPublish(String productName, int quantity, String eventId) {
        Product product = productRepository.findByName(productName)
                .orElseThrow(() -> new IllegalStateException("нет товара: " + productName));

        Order order = orderRepository.save(Order.builder().product(product).build());

        eventWriter.publishOrderCreated(eventId, order.getId(),
                "order=" + order.getId() + ";product=" + productName + ";qty=" + quantity);

        if (product.getStockQuantity() < quantity) {
            throw new IllegalStateException("недостаточно остатка: " + productName);
        }
        return order.getId();
    }
}
