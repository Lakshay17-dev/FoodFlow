package com.foodflow.restaurant.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.foodflow.restaurant.domain.Restaurant;

public interface RestaurantRepository
        extends JpaRepository<Restaurant, UUID>, JpaSpecificationExecutor<Restaurant> {

    Page<Restaurant> findByOwnerId(UUID ownerId, Pageable pageable);
}