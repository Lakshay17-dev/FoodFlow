package com.foodflow.order.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.foodflow.messaging.EventCodec;
import com.foodflow.messaging.EventEnvelope;
import com.foodflow.messaging.EventTypes;
import com.foodflow.messaging.Events.RestaurantAccepted;
import com.foodflow.messaging.Events.RestaurantRejected;
import com.foodflow.messaging.Topics;
import com.foodflow.order.domain.OrderStatus;
import com.foodflow.order.service.OrderStatusUpdater;

@Component
public class RestaurantEventsListener {

    private static final Logger log = LoggerFactory.getLogger(RestaurantEventsListener.class);

    private final EventCodec codec;
    private final OrderStatusUpdater updater;

    public RestaurantEventsListener(EventCodec codec, OrderStatusUpdater updater) {
        this.codec = codec;
        this.updater = updater;
    }

    @KafkaListener(topics = Topics.RESTAURANT_EVENTS, groupId = "order-service")
    public void onMessage(String json) {
        EventEnvelope event = codec.parse(json);

        switch (event.eventType()) {
            case EventTypes.RESTAURANT_ACCEPTED -> {
                RestaurantAccepted payload = codec.payload(event, RestaurantAccepted.class);
                updater.apply(event, payload.orderId(), OrderStatus.RESTAURANT_ACCEPTED);
            }
            case EventTypes.RESTAURANT_REJECTED -> {
                RestaurantRejected payload = codec.payload(event, RestaurantRejected.class);
                updater.apply(event, payload.orderId(), OrderStatus.REJECTED);
            }
            default -> log.debug("Ignoring event type {}", event.eventType());
        }
    }
}