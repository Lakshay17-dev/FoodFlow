package com.foodflow.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderStatusProgressTest {

    @Test
    void happyPathMayJumpForwardWhenEventsArriveOutOfOrder() {
        assertThat(OrderStatus.PENDING.canTransitionTo(OrderStatus.PAYMENT_AUTHORIZED)).isTrue();
        assertThat(OrderStatus.RESTAURANT_ACCEPTED.canTransitionTo(OrderStatus.CONFIRMED)).isTrue();
    }

    @Test
    void staleEventsCannotMoveTheOrderBackward() {
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.RESTAURANT_ACCEPTED)).isFalse();
        assertThat(OrderStatus.PAYMENT_AUTHORIZED.canTransitionTo(OrderStatus.PENDING)).isFalse();
        assertThat(OrderStatus.DELIVERED.canTransitionTo(OrderStatus.CANCELLED)).isFalse();
    }

    @Test
    void paymentFailureOnlyBeforeAuthorization() {
        assertThat(OrderStatus.RESTAURANT_ACCEPTED.canTransitionTo(OrderStatus.PAYMENT_FAILED)).isTrue();
        assertThat(OrderStatus.PAYMENT_AUTHORIZED.canTransitionTo(OrderStatus.PAYMENT_FAILED)).isFalse();
    }

    @Test
    void cancellationIsPossibleFromEveryNonTerminalPreDeliveryState() {
        assertThat(OrderStatus.PENDING.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.RESTAURANT_ACCEPTED.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
        assertThat(OrderStatus.PAYMENT_AUTHORIZED.canTransitionTo(OrderStatus.CANCELLED)).isTrue();
    }
}