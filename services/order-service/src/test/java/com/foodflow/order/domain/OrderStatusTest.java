package com.foodflow.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void happyPathIsAllowed() {
        assertThat(OrderStatus.PENDING.canTransitionTo(OrderStatus.RESTAURANT_ACCEPTED)).isTrue();
        assertThat(OrderStatus.RESTAURANT_ACCEPTED.canTransitionTo(OrderStatus.PAYMENT_AUTHORIZED)).isTrue();
        assertThat(OrderStatus.PAYMENT_AUTHORIZED.canTransitionTo(OrderStatus.CONFIRMED)).isTrue();
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.OUT_FOR_DELIVERY)).isTrue();
        assertThat(OrderStatus.OUT_FOR_DELIVERY.canTransitionTo(OrderStatus.DELIVERED)).isTrue();
    }

    @Test
    void terminalStatesNeverMove() {
        for (OrderStatus terminal : new OrderStatus[] {
                OrderStatus.REJECTED, OrderStatus.PAYMENT_FAILED,
                OrderStatus.CANCELLED, OrderStatus.DELIVERED
        }) {
            for (OrderStatus next : OrderStatus.values()) {
                assertThat(terminal.canTransitionTo(next)).isFalse();
            }
        }
    }

    @Test
    void rejectedOrderCannotBeAcceptedLater() {
        Order order = new Order(
                java.util.UUID.randomUUID(),
                java.util.UUID.randomUUID(),
                "INR", "k", "h"
        );

        assertThat(order.transitionTo(OrderStatus.REJECTED)).isTrue();
        assertThat(order.transitionTo(OrderStatus.RESTAURANT_ACCEPTED)).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }
}