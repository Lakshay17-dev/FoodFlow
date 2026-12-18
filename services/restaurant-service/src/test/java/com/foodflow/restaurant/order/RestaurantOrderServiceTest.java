package com.foodflow.restaurant.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.messaging.EventCodec;
import com.foodflow.messaging.EventEnvelope;
import com.foodflow.messaging.EventTypes;
import com.foodflow.messaging.Events.OrderCreated;
import com.foodflow.messaging.Events.OrderLine;
import com.foodflow.restaurant.domain.Restaurant;
import com.foodflow.restaurant.repository.RestaurantRepository;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class RestaurantOrderServiceTest {

    @Mock
    RestaurantOrderRepository orders;

    @Mock
    RestaurantRepository restaurants;

    @Mock
    ProcessedEventRepository processed;

    @Mock
    ApplicationEventPublisher events;

    private final EventCodec codec = new EventCodec(JsonMapper.builder().build());

    private final UUID ownerId = UUID.randomUUID();

    private final Restaurant restaurant = new Restaurant(
            ownerId, "Spice Hub", null, "Indian", "Pune", "MG Road 1");

    private RestaurantOrderService service() {
        return new RestaurantOrderService(orders, restaurants, processed, codec, events);
    }

    private EventEnvelope orderCreated(UUID orderId) {
        OrderCreated payload = new OrderCreated(
                orderId,
                UUID.randomUUID(),
                restaurant.getId(),
                List.of(new OrderLine(
                        UUID.randomUUID(), "Paneer Tikka", 2, new BigDecimal("249.00"))),
                new BigDecimal("498.00"),
                "INR");

        return new EventEnvelope(
                UUID.randomUUID(),
                EventTypes.ORDER_CREATED,
                1,
                Instant.now(),
                orderId.toString(),
                "corr",
                payload);
    }

    @Test
    void duplicateEventIsIgnored() {
        EventEnvelope event = orderCreated(UUID.randomUUID());
        when(processed.insertIfAbsent(event.eventId())).thenReturn(0);

        service().handleOrderCreated(event);

        verify(orders, never()).save(any());
        verify(events, never()).publishEvent(any());
    }

    @Test
    void openRestaurantReceivesPendingOrder() {
        restaurant.setOpen(true);

        EventEnvelope event = orderCreated(UUID.randomUUID());

        when(processed.insertIfAbsent(event.eventId())).thenReturn(1);
        when(restaurants.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        service().handleOrderCreated(event);

        ArgumentCaptor<RestaurantOrder> saved =
                ArgumentCaptor.forClass(RestaurantOrder.class);

        verify(orders).save(saved.capture());

        assertThat(saved.getValue().getStatus())
                .isEqualTo(RestaurantOrder.Status.PENDING_DECISION);

        verify(events, never()).publishEvent(any());
    }

    @Test
    void closedRestaurantAutomaticallyRejectsOrder() {
        EventEnvelope event = orderCreated(UUID.randomUUID());

        when(processed.insertIfAbsent(event.eventId())).thenReturn(1);
        when(restaurants.findById(restaurant.getId())).thenReturn(Optional.of(restaurant));

        service().handleOrderCreated(event);

        ArgumentCaptor<RestaurantOrder> saved =
                ArgumentCaptor.forClass(RestaurantOrder.class);

        verify(orders).save(saved.capture());

        assertThat(saved.getValue().getStatus())
                .isEqualTo(RestaurantOrder.Status.REJECTED);

        ArgumentCaptor<RestaurantDecisionMade> decision =
                ArgumentCaptor.forClass(RestaurantDecisionMade.class);

        verify(events).publishEvent(decision.capture());

        assertThat(decision.getValue().eventType())
                .isEqualTo(EventTypes.RESTAURANT_REJECTED);
    }

    @Test
    void secondDecisionOnSameOrderConflicts() {
        UUID orderId = UUID.randomUUID();

        RestaurantOrder order = new RestaurantOrder(
                orderId,
                restaurant.getId(),
                UUID.randomUUID(),
                new BigDecimal("498.00"),
                "INR",
                "2 x Paneer Tikka");

        order.accept();

        when(restaurants.findById(restaurant.getId()))
                .thenReturn(Optional.of(restaurant));

        when(orders.findById(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service().reject(
                restaurant.getId(),
                orderId,
                new AuthUser(ownerId, Set.of("RESTAURANT_OWNER")),
                "too busy"))
                .isInstanceOfSatisfying(
                        ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void anotherOwnerCannotDecideOrder() {
        UUID orderId = UUID.randomUUID();

        when(restaurants.findById(restaurant.getId()))
                .thenReturn(Optional.of(restaurant));

        assertThatThrownBy(() -> service().accept(
                restaurant.getId(),
                orderId,
                new AuthUser(UUID.randomUUID(), Set.of("RESTAURANT_OWNER")),
                20))
                .isInstanceOfSatisfying(
                        ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}