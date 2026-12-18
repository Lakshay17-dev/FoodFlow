package com.foodflow.order.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.common.web.PageResponse;
import com.foodflow.order.domain.OrderStatus;
import com.foodflow.order.dto.OrderDtos.CreateOrderRequest;
import com.foodflow.order.dto.OrderDtos.CreateResult;
import com.foodflow.order.dto.OrderDtos.OrderResponse;
import com.foodflow.order.dto.OrderDtos.OrderSummary;
import com.foodflow.order.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {

        if (idempotencyKey == null || idempotencyKey.isBlank()
                || idempotencyKey.length() > 80) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "IDEMPOTENCY_KEY_REQUIRED",
                    "Send an Idempotency-Key header (1 to 80 characters, e.g. a UUID)");
        }

        CreateResult result = service.create(
                AuthUser.from(jwt), idempotencyKey.trim(), request);

        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(result.order());
        }

        return ResponseEntity.ok()
                .header("Idempotent-Replayed", "true")
                .body(result.order());
    }

    @GetMapping("/{id}")
    public OrderResponse get(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        return service.get(id, AuthUser.from(jwt));
    }

    @GetMapping
    public PageResponse<OrderSummary> history(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(
                service.history(AuthUser.from(jwt), status, page, size));
    }
}