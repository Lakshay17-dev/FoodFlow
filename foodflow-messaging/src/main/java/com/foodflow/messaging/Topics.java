package com.foodflow.messaging;

public final class Topics {

    public static final String ORDER_EVENTS = "order.events";
    public static final String RESTAURANT_EVENTS = "restaurant.events";
    public static final String PAYMENT_EVENTS = "payment.events";
    public static final String DELIVERY_EVENTS = "delivery.events";

    public static final String DLT_SUFFIX = "-dlt";

    private Topics() {
    }

    public static String dlt(String topic) {
        return topic + DLT_SUFFIX;
    }
}