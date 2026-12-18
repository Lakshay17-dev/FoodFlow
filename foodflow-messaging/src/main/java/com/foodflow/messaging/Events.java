package com.foodflow.messaging;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonFormat;

/** Payload records, version 1. Add fields only as optional; renames or removals need a new version. */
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

    public record PaymentAuthorized(
            UUID orderId,
            UUID paymentId,
            UUID customerId,
            UUID restaurantId,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
            String currency) {
    }

    public record PaymentFailed(UUID orderId, UUID customerId, String reason) {
    }

    public record PaymentCaptured(UUID orderId, UUID paymentId) {
    }

    public record PaymentVoided(UUID orderId, UUID paymentId, String reason) {
    }

    public record DeliveryAssigned(UUID orderId, UUID deliveryId, UUID partnerId, String partnerName) {
    }

    public record DeliveryAssignmentFailed(UUID orderId, String reason) {
    }

    /** status is an Order status name: OUT_FOR_DELIVERY or DELIVERED. */
    public record DeliveryStatusChanged(UUID orderId, UUID deliveryId, String status) {
    }
}