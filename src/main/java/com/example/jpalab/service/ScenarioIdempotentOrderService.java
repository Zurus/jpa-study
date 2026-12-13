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
import java.util.List;
import java.util.Optional;

/**
 * Тема 45, кейс 58: создание заказа по clientOrderId
 * (idempotency-ключу клиента).
 *
 * <p>Клиент шлёт запрос «создай заказ», может повторить его
 * (таймаут/ретраи) с тем же {@code clientOrderId}. Контракт:
 * повторный запрос возвращает уже созданный заказ — без дубля
 * заказа и без дублей его строк.</p>
 */
@Service("scenarioIdempotentOrderService")
public class ScenarioIdempotentOrderService {

    /** Строка заказа в запросе создания. */
    public record OrderLine(Long productId, int quantity, BigDecimal price) {
    }

    private final OrderRepository orderRepository;

    @PersistenceContext
    private EntityManager em;

    public ScenarioIdempotentOrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /**
     * Создаёт заказ с {@code clientOrderId} или возвращает уже
     * созданный заказ с таким ключом.
     *
     * @return id заказа
     */
    @Transactional
    public Long createOrderIfAbsent(String clientOrderId, List<OrderLine> lines) {
        // Баг: проверки «уже есть?» нет — каждый вызов создаёт
        // НОВЫЙ заказ: повторный запрос с тем же clientOrderId
        // роняет операцию нарушением UNIQUE (client_order_id).
        Order order = Order.builder().clientOrderId(clientOrderId).build();
        for (OrderLine line : lines) {
            OrderItem item = OrderItem.builder()
                    .product(em.getReference(Product.class, line.productId()))
                    .quantity(line.quantity())
                    .price(line.price())
                    .order(order)
                    .build();
            order.getItems().add(item);
        }
        order.setTotalAmount(order.getItems().stream()
                .map(i -> BigDecimal.valueOf(i.getQuantity()).multiply(i.getPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return orderRepository.save(order).getId();
    }
}
