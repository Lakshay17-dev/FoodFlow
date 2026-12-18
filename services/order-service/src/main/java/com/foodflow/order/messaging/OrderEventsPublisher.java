package com.foodflow.order.messaging;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.foodflow.messaging.EventPublisher;
import com.foodflow.messaging.EventTypes;
import com.foodflow.messaging.Topics;

@Component
public class OrderEventsPublisher {

    private final EventPublisher publisher;

    public OrderEventsPublisher(EventPublisher publisher) {
        this.publisher = publisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onOrderPlaced(OrderPlaced placed) {
        publisher.publish(
                Topics.ORDER_EVENTS,
                EventTypes.ORDER_CREATED,
                placed.payload().orderId(),
                placed.payload());
    }
}