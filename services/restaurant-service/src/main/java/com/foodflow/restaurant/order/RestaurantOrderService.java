package com.foodflow.restaurant.order;

import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.messaging.EventCodec;
import com.foodflow.messaging.EventEnvelope;
import com.foodflow.messaging.EventTypes;
import com.foodflow.messaging.Events.OrderCreated;
import com.foodflow.messaging.Events.RestaurantAccepted;
import com.foodflow.messaging.Events.RestaurantRejected;
import com.foodflow.restaurant.domain.Restaurant;
import com.foodflow.restaurant.repository.RestaurantRepository;

@Service
public class RestaurantOrderService {

    private static final Logger log = LoggerFactory.getLogger(RestaurantOrderService.class);

    private final RestaurantOrderRepository orders;
    private final RestaurantRepository restaurants;
    private final ProcessedEventRepository processed;
    private final EventCodec codec;
    private final ApplicationEventPublisher events;

    public RestaurantOrderService(
            RestaurantOrderRepository orders,
            RestaurantRepository restaurants,
            ProcessedEventRepository processed,
            EventCodec codec,
            ApplicationEventPublisher events) {
        this.orders = orders;
        this.restaurants = restaurants;
        this.processed = processed;
        this.codec = codec;
        this.events = events;
    }

    @Transactional
    public void handleOrderCreated(EventEnvelope event) {
        if (processed.insertIfAbsent(event.eventId()) == 0) {
            log.info("Duplicate event {} ignored", event.eventId());
            return;
        }

        OrderCreated oc = codec.payload(event, OrderCreated.class);

        String summary = oc.items().stream()
                .map(item -> item.quantity() + " x " + item.name())
                .collect(Collectors.joining(", "));

        RestaurantOrder order = new RestaurantOrder(
                oc.orderId(),
                oc.restaurantId(),
                oc.customerId(),
                oc.totalAmount(),
                oc.currency(),
                summary);

        Restaurant restaurant = restaurants.findById(oc.restaurantId()).orElse(null);

        if (restaurant == null || !restaurant.isOpen()) {
            order.reject("RESTAURANT_CLOSED");
            orders.save(order);
            publishRejected(order);
            return;
        }

        orders.save(order);
    }

    @Transactional(readOnly = true)
    public Page<RestaurantOrder> list(
            UUID restaurantId, AuthUser caller,
            RestaurantOrder.Status status, int page, int size) {

        assertCanManage(restaurantId, caller);

        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by("createdAt").ascending());

        return status == null
                ? orders.findByRestaurantId(restaurantId, pageable)
                : orders.findByRestaurantIdAndStatus(restaurantId, status, pageable);
    }

    @Transactional
    public RestaurantOrder accept(
            UUID restaurantId, UUID orderId, AuthUser caller, int prepMinutes) {

        assertCanManage(restaurantId, caller);

        RestaurantOrder order = find(restaurantId, orderId);

        if (!order.accept()) {
            throw alreadyDecided();
        }

        events.publishEvent(new RestaurantDecisionMade(
                EventTypes.RESTAURANT_ACCEPTED,
                orderId,
                new RestaurantAccepted(orderId, restaurantId, prepMinutes)));

        return order;
    }

    @Transactional
    public RestaurantOrder reject(
            UUID restaurantId, UUID orderId, AuthUser caller, String reason) {

        assertCanManage(restaurantId, caller);

        RestaurantOrder order = find(restaurantId, orderId);

        if (!order.reject(reason)) {
            throw alreadyDecided();
        }

        publishRejected(order);
        return order;
    }

    private void publishRejected(RestaurantOrder order) {
        events.publishEvent(new RestaurantDecisionMade(
                EventTypes.RESTAURANT_REJECTED,
                order.getOrderId(),
                new RestaurantRejected(
                        order.getOrderId(),
                        order.getRestaurantId(),
                        order.getReason())));
    }

    private RestaurantOrder find(UUID restaurantId, UUID orderId) {
        return orders.findById(orderId)
                .filter(order -> order.getRestaurantId().equals(restaurantId))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "ORDER_NOT_FOUND",
                        "Order not found"));
    }

    private void assertCanManage(UUID restaurantId, AuthUser caller) {
        Restaurant restaurant = restaurants.findById(restaurantId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "RESTAURANT_NOT_FOUND",
                        "Restaurant not found"));

        if (!caller.isAdmin() && !restaurant.getOwnerId().equals(caller.id())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_RESTAURANT_OWNER",
                    "You do not own this restaurant");
        }
    }

    private static ApiException alreadyDecided() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "ORDER_ALREADY_DECIDED",
                "This order was already decided");
    }
}