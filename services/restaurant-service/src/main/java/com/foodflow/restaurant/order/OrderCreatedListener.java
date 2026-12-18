package com.foodflow.restaurant.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.foodflow.messaging.EventCodec;
import com.foodflow.messaging.EventEnvelope;
import com.foodflow.messaging.EventTypes;
import com.foodflow.messaging.Topics;

@Component
public class OrderCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);

    private final EventCodec codec;
    private final RestaurantOrderService service;

    public OrderCreatedListener(EventCodec codec, RestaurantOrderService service) {
        this.codec = codec;
        this.service = service;
    }

    @KafkaListener(topics = Topics.ORDER_EVENTS, groupId = "restaurant-service")
    public void onMessage(String json) {
        EventEnvelope event = codec.parse(json);

        if (EventTypes.ORDER_CREATED.equals(event.eventType())) {
            service.handleOrderCreated(event);
        } else {
            log.debug("Ignoring event type {}", event.eventType());
        }
    }
}