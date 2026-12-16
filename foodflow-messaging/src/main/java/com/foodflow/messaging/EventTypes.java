package com.foodflow.messaging;

public final class EventTypes {

    public static final String ORDER_CREATED = "OrderCreated";
    public static final String RESTAURANT_ACCEPTED = "RestaurantAccepted";
    public static final String RESTAURANT_REJECTED = "RestaurantRejected";

    private EventTypes() {
    }
}