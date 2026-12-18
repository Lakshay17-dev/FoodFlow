package com.foodflow.order.domain;

public enum OrderStatus {
    PENDING,
    RESTAURANT_ACCEPTED,
    REJECTED,
    PAYMENT_AUTHORIZED,
    PAYMENT_FAILED,
    CONFIRMED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED;

    /**
     * Monotonic progress: the happy path may skip ahead when events from
     * different topics arrive out of order, but never move backward.
     * Failure states are reachable only from earlier states.
     */
    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PENDING -> next == RESTAURANT_ACCEPTED || next == PAYMENT_AUTHORIZED
                    || next == CONFIRMED || next == REJECTED
                    || next == PAYMENT_FAILED || next == CANCELLED;
            case RESTAURANT_ACCEPTED -> next == PAYMENT_AUTHORIZED || next == CONFIRMED
                    || next == PAYMENT_FAILED || next == CANCELLED;
            case PAYMENT_AUTHORIZED -> next == CONFIRMED || next == CANCELLED;
            case CONFIRMED -> next == OUT_FOR_DELIVERY || next == DELIVERED
                    || next == CANCELLED;
            case OUT_FOR_DELIVERY -> next == DELIVERED;
            case REJECTED, PAYMENT_FAILED, CANCELLED, DELIVERED -> false;
        };
    }
}