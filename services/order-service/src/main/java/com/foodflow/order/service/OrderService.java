package com.foodflow.order.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.messaging.Events.OrderCreated;
import com.foodflow.messaging.Events.OrderLine;
import com.foodflow.order.client.RemoteClients;
import com.foodflow.order.client.RemoteClients.MenuItemInfo;
import com.foodflow.order.domain.Order;
import com.foodflow.order.domain.OrderStatus;
import com.foodflow.order.dto.OrderDtos.CreateOrderRequest;
import com.foodflow.order.dto.OrderDtos.CreateResult;
import com.foodflow.order.dto.OrderDtos.OrderLineRequest;
import com.foodflow.order.dto.OrderDtos.OrderLineResponse;
import com.foodflow.order.dto.OrderDtos.OrderResponse;
import com.foodflow.order.dto.OrderDtos.OrderSummary;
import com.foodflow.order.messaging.OrderPlaced;
import com.foodflow.order.repository.OrderRepository;

@Service
public class OrderService {

    private static final String CURRENCY = "INR";

    private final OrderRepository orders;
    private final TransactionTemplate tx;
    private final RemoteClients remote;
    private final ApplicationEventPublisher events;

    public OrderService(OrderRepository orders, TransactionTemplate tx,
                        RemoteClients remote, ApplicationEventPublisher events) {
        this.orders = orders;
        this.tx = tx;
        this.remote = remote;
        this.events = events;
    }

    public CreateResult create(AuthUser caller, String idempotencyKey, CreateOrderRequest req) {
        String hash = fingerprint(req);

        var existing = orders.findByCustomerAndKey(caller.id(), idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), hash);
        }

        validateLines(req);

        if (!remote.restaurant(req.restaurantId()).open()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "RESTAURANT_CLOSED",
                    "The restaurant is not accepting orders right now");
        }

        Order order = new Order(caller.id(), req.restaurantId(), CURRENCY, idempotencyKey, hash);

        for (OrderLineRequest line : req.items()) {
            MenuItemInfo item = remote.menuItem(req.restaurantId(), line.menuItemId());

            if (!item.available()) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "ITEM_UNAVAILABLE",
                        item.name() + " is not available");
            }

            order.addItem(item.id(), item.name(), line.quantity(), item.price());
        }

        try {
            tx.execute(status -> {
                orders.saveAndFlush(order);
                events.publishEvent(new OrderPlaced(toEvent(order)));
                return null;
            });
        } catch (DataIntegrityViolationException e) {
            var winner = orders.findByCustomerAndKey(caller.id(), idempotencyKey)
                    .orElseThrow(() -> e);
            return replay(winner, hash);
        }

        return new CreateResult(toResponse(order), true);
    }

    public OrderResponse get(UUID orderId, AuthUser caller) {
        Order order = orders.findWithItemsById(orderId)
                .filter(o -> caller.isAdmin() || o.getCustomerId().equals(caller.id()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "ORDER_NOT_FOUND", "Order not found"));

        return toResponse(order);
    }

    public Page<OrderSummary> history(AuthUser caller, OrderStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by("createdAt").descending());

        Page<Order> result = status == null
                ? orders.findByCustomerId(caller.id(), pageable)
                : orders.findByCustomerIdAndStatus(caller.id(), status, pageable);

        return result.map(o -> new OrderSummary(
                o.getId(), o.getRestaurantId(), o.getStatus(),
                o.getTotalAmount(), o.getCreatedAt()));
    }

    private CreateResult replay(Order existing, String hash) {
        if (!existing.getRequestHash().equals(hash)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "IDEMPOTENCY_KEY_REUSED",
                    "This Idempotency-Key was already used with a different request");
        }

        return new CreateResult(toResponse(existing), false);
    }

    private static void validateLines(CreateOrderRequest req) {
        Set<UUID> seen = new HashSet<>();

        for (OrderLineRequest line : req.items()) {
            if (!seen.add(line.menuItemId())) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "DUPLICATE_ITEM_LINE",
                        "Each menu item may appear only once; change its quantity instead");
            }
        }
    }

    static String fingerprint(CreateOrderRequest req) {
        List<String> parts = new ArrayList<>();

        req.items().stream()
                .sorted(Comparator.comparing(OrderLineRequest::menuItemId))
                .forEach(line -> parts.add(line.menuItemId() + ":" + line.quantity()));

        String canonical = req.restaurantId() + "|" + String.join(";", parts);

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static OrderCreated toEvent(Order order) {
        List<OrderLine> lines = order.getItems().stream()
                .map(item -> new OrderLine(
                        item.getMenuItemId(), item.getName(),
                        item.getQuantity(), item.getUnitPrice()))
                .toList();

        return new OrderCreated(
                order.getId(), order.getCustomerId(), order.getRestaurantId(),
                lines, order.getTotalAmount(), order.getCurrency());
    }

    static OrderResponse toResponse(Order order) {
        List<OrderLineResponse> lines = order.getItems().stream()
                .map(item -> new OrderLineResponse(
                        item.getMenuItemId(), item.getName(),
                        item.getQuantity(), item.getUnitPrice()))
                .toList();

        return new OrderResponse(
                order.getId(), order.getRestaurantId(), order.getStatus(),
                order.getTotalAmount(), order.getCurrency(),
                lines, order.getCreatedAt());
    }
}