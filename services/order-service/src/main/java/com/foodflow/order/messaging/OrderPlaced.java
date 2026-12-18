package com.foodflow.order.messaging;

import com.foodflow.messaging.Events.OrderCreated;

public record OrderPlaced(OrderCreated payload) {
}