package com.foodflow.order.service;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodflow.messaging.EventEnvelope;
import com.foodflow.order.domain.Order;
import com.foodflow.order.domain.OrderStatus;
import com.foodflow.order.repository.OrderRepository;
import com.foodflow.order.repository.ProcessedEventRepository;

@Service
public class OrderStatusUpdater {

    private static final Logger log = LoggerFactory.getLogger(OrderStatusUpdater.class);

    private final OrderRepository orders;
    private final ProcessedEventRepository processed;

    public OrderStatusUpdater(OrderRepository orders, ProcessedEventRepository processed) {
        this.orders = orders;
        this.processed = processed;
    }

    @Transactional
    public void apply(EventEnvelope event, UUID orderId, OrderStatus target) {
        if (processed.insertIfAbsent(event.eventId()) == 0) {
            log.info("Duplicate event {} ({}) ignored", event.eventId(), event.eventType());
            return;
        }

        Order order = orders.findById(orderId).orElseThrow(() ->
                new IllegalStateException(
                        "Order " + orderId + " not found for event " + event.eventId()));

        if (order.transitionTo(target)) {
            log.info("Order {} -> {} (event {})", orderId, target, event.eventId());
        } else {
            log.warn("Order {} ignored {} because current status is {}",
                    orderId, target, order.getStatus());
        }
    }
}