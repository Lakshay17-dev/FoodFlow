package com.foodflow.restaurant.messaging;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.foodflow.messaging.EventPublisher;
import com.foodflow.messaging.Topics;
import com.foodflow.restaurant.order.RestaurantDecisionMade;

@Component
public class DecisionEventsPublisher {

    private final EventPublisher publisher;

    public DecisionEventsPublisher(EventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onDecision(RestaurantDecisionMade decision) {
        publisher.publish(
                Topics.RESTAURANT_EVENTS,
                decision.eventType(),
                decision.orderId(),
                decision.payload());
    }
}