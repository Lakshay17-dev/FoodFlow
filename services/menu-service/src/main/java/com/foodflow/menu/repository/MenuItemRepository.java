package com.foodflow.menu.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.foodflow.menu.domain.MenuItem;

public interface MenuItemRepository extends JpaRepository<MenuItem, UUID> {

    Page<MenuItem> findByRestaurantId(UUID restaurantId, Pageable pageable);

    Page<MenuItem> findByRestaurantIdAndCategoryIgnoreCase(
            UUID restaurantId, String category, Pageable pageable);

    Optional<MenuItem> findByIdAndRestaurantId(UUID id, UUID restaurantId);
}
