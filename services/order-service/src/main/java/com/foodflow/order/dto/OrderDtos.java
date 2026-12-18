package com.foodflow.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.foodflow.order.domain.OrderStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record OrderLineRequest(
            @NotNull UUID menuItemId,
            @Min(1) @Max(20) int quantity) {
    }

    public record CreateOrderRequest(
            @NotNull UUID restaurantId,
            @NotEmpty @Size(max = 20) List<@Valid OrderLineRequest> items) {
    }

    public record OrderLineResponse(
            UUID menuItemId,
            String name,
            int quantity,
            BigDecimal unitPrice) {
    }

    public record OrderResponse(
            UUID id,
            UUID restaurantId,
            OrderStatus status,
            BigDecimal totalAmount,
            String currency,
            List<OrderLineResponse> items,
            Instant createdAt) {
    }

    public record OrderSummary(
            UUID id,
            UUID restaurantId,
            OrderStatus status,
            BigDecimal totalAmount,
            Instant createdAt) {
    }

    public record CreateResult(OrderResponse order, boolean created) {
    }
}