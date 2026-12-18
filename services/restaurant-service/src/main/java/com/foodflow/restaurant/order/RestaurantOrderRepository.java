package com.foodflow.restaurant.order;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RestaurantOrderRepository extends JpaRepository<RestaurantOrder, UUID> {

    Page<RestaurantOrder> findByRestaurantIdAndStatus(
            UUID restaurantId, RestaurantOrder.Status status, Pageable pageable);

    Page<RestaurantOrder> findByRestaurantId(UUID restaurantId, Pageable pageable);
}