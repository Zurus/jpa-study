package com.example.jpalab.service;

import com.example.jpalab.dto.OrderItemDto;
import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.entity.Product;
import com.example.jpalab.repository.OrderItemRepository;
import com.example.jpalab.repository.OrderRepository;
import com.example.jpalab.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Тема 45, кейс 37: aggregate consistency — Order и OrderItems.
 *
 * <p>Сценарий: создание заказа с элементами: строка orders, элементы
 * order_items и totalAmount — одна транзакционная единица.
 * Несуществующий {@code productId} в DTO ⇒ {@code IllegalArgumentException}
 * и полный откат: в БД не остаётся ни строки orders, ни строк
 * order_items (даже валидный элемент не сохраняется «частично»).</p>
 */
@Service("scenarioOrderTotalService")
public class ScenarioOrderTotalService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;

    public ScenarioOrderTotalService(OrderRepository orderRepository,
                                     OrderItemRepository orderItemRepository,
                                     ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
    }

    /**
     * Создаёт заказ по списку элементов DTO и возвращает id заказа.
     */
    public Long createOrder(List<OrderItemDto> items) {
        Order order = new Order();
        order.setOrderDate(LocalDateTime.now());
        order = orderRepository.save(order);

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemDto dto : items) {
            Product product = productRepository.findById(dto.productId())
                    .orElseThrow(() -> new IllegalArgumentException("нет товара: " + dto.productId()));

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(dto.quantity());
            item.setPrice(dto.price());
            order.getItems().add(item);
            orderItemRepository.save(item);

            total = total.add(dto.price().multiply(BigDecimal.valueOf(dto.quantity())));
        }

        order.setTotalAmount(total);
        orderRepository.save(order);
        return order.getId();
    }
}
