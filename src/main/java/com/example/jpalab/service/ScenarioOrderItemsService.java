package com.example.jpalab.service;

import com.example.jpalab.entity.Order;
import com.example.jpalab.entity.OrderItem;
import com.example.jpalab.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Тема 45, кейс 24: ленивая коллекция элементов заказа.
 *
 * Сценарий: метод возвращает количество товаров в каждом элементе
 * заказа (список количеств). Коллекция {@code Order.items} ленивая
 * (LAZY) и читается только в рамках открытой сессии/транзакции.
 *
 * Сейчас метод не работает в транзакции: заказ загружается отдельным
 * (уже завершённым) вызовом репозитория, а коллекция элементов
 * вычитывается ПОСЛЕ его завершения — вне сессии. Найди баг и сделай
 * так, чтобы коллекция читалась внутри открытой транзакции.
 */
@Service
public class ScenarioOrderItemsService {

    private final OrderRepository orderRepository;

    public ScenarioOrderItemsService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public List<Integer> orderItemQuantities(Long orderId) {
        // Заказ загружается своим собственным (мгновенно завершающимся) вызовом репозитория.
        Order order = orderRepository.findById(orderId).orElseThrow();

        List<Integer> quantities = new ArrayList<>();
        // Коллекция items ленивая: после завершения вызова findById сессии больше нет.
        for (OrderItem item : order.getItems()) {
            quantities.add(item.getQuantity());
        }
        return quantities;
    }
}
