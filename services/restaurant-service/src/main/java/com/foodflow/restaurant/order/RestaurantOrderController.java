package com.foodflow.restaurant.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.PageResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/restaurants/{restaurantId}/orders")
@PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
public class RestaurantOrderController {

    public record AcceptRequest(@Min(5) @Max(180) Integer estimatedPrepMinutes) {
    }

    public record RejectRequest(@NotBlank @Size(max = 300) String reason) {
    }

    public record RestaurantOrderResponse(
            UUID orderId,
            UUID restaurantId,
            UUID customerId,
            BigDecimal totalAmount,
            String currency,
            String items,
            RestaurantOrder.Status status,
            String reason,
            Instant createdAt) {

        static RestaurantOrderResponse of(RestaurantOrder order) {
            return new RestaurantOrderResponse(
                    order.getOrderId(),
                    order.getRestaurantId(),
                    order.getCustomerId(),
                    order.getTotalAmount(),
                    order.getCurrency(),
                    order.getItemsSummary(),
                    order.getStatus(),
                    order.getReason(),
                    order.getCreatedAt());
        }
    }

    private final RestaurantOrderService service;

    public RestaurantOrderController(RestaurantOrderService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<RestaurantOrderResponse> list(
            @PathVariable UUID restaurantId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) RestaurantOrder.Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return PageResponse.of(
                service.list(restaurantId, AuthUser.from(jwt), status, page, size)
                        .map(RestaurantOrderResponse::of));
    }

    @PostMapping("/{orderId}/accept")
    public RestaurantOrderResponse accept(
            @PathVariable UUID restaurantId,
            @PathVariable UUID orderId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody(required = false) AcceptRequest body) {

        int prep = body == null || body.estimatedPrepMinutes() == null
                ? 20 : body.estimatedPrepMinutes();

        return RestaurantOrderResponse.of(
                service.accept(restaurantId, orderId, AuthUser.from(jwt), prep));
    }

    @PostMapping("/{orderId}/reject")
    public RestaurantOrderResponse reject(
            @PathVariable UUID restaurantId,
            @PathVariable UUID orderId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RejectRequest body) {

        return RestaurantOrderResponse.of(
                service.reject(restaurantId, orderId, AuthUser.from(jwt), body.reason()));
    }
}