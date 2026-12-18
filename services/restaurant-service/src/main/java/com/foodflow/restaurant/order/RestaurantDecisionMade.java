package com.foodflow.restaurant.order;

import java.util.UUID;

public record RestaurantDecisionMade(String eventType, UUID orderId, Object payload) {
}