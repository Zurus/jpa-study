package com.example.jpalab.service;

import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Тема 45, кейс 54: изменение агрегата заказа.
 *
 * <p>Предметная область: заказ — неизменяемый после отмены.
 * CANCELLED-заказ не должен принимать новые элементы и не должен
 * менять {@code totalAmount}: статусный инвариант «отменён =
 * заморожен».</p>
 */
@Service("scenarioCancelledOrderService")
public class ScenarioCancelledOrderService {

    private final OrderRepository orderRepository;

    @PersistenceContext
    private EntityManager em;

    public ScenarioCancelledOrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /**
     * Добавляет элемент в заказ и пересчитывает totalAmount.
     */
    @Transactional
    public void addOrderItem(Long orderId, Long productId, int quantity, BigDecimal price) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("нет заказа: " + orderId));
        // Баг: статус заказа не проверяется: в отменённый
        // (CANCELLED) заказ элемент добавляется, totalAmount
        // пересчитывается — инвариант «отменён = заморожен»
        // нарушается.
        OrderItem item = OrderItem.builder()
                .product(em.getReference(Product.class, productId))
                .quantity(quantity)
                .price(price)
                .order(order)
                .build();
        order.getItems().add(item);
        recalculateTotal(order);
    }

    private void recalculateTotal(Order order) {
        BigDecimal total = order.getItems().stream()
                .map(i -> BigDecimal.valueOf(i.getQuantity()).multiply(i.getPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalAmount(total);
    }
}
