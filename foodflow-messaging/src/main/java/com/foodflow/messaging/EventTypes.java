package com.foodflow.messaging;

public final class EventTypes {

    public static final String ORDER_CREATED = "OrderCreated";
    public static final String RESTAURANT_ACCEPTED = "RestaurantAccepted";
    public static final String RESTAURANT_REJECTED = "RestaurantRejected";

    public static final String PAYMENT_AUTHORIZED = "PaymentAuthorized";
    public static final String PAYMENT_FAILED = "PaymentFailed";
    public static final String PAYMENT_CAPTURED = "PaymentCaptured";
    public static final String PAYMENT_VOIDED = "PaymentVoided";

    public static final String DELIVERY_ASSIGNED = "DeliveryAssigned";
    public static final String DELIVERY_ASSIGNMENT_FAILED = "DeliveryAssignmentFailed";
    public static final String DELIVERY_STATUS_CHANGED = "DeliveryStatusChanged";

    private EventTypes() {
    }
}