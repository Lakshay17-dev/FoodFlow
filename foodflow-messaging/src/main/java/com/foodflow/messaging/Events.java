package com.foodflow.messaging;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;

/** Payload records, version 1. Breaking changes require a new event version. */
public final class Events {

    private Events() {
    }

    public record OrderLine(
            UUID menuItemId,
            String name,
            int quantity,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal unitPrice) {
    }

    public record OrderCreated(
            UUID orderId,
            UUID customerId,
            UUID restaurantId,
            List<OrderLine> items,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal totalAmount,
            String currency) {
    }

    public record RestaurantAccepted(UUID orderId, UUID restaurantId, int estimatedPrepMinutes) {
    }

    public record RestaurantRejected(UUID orderId, UUID restaurantId, String reason) {
    }
}