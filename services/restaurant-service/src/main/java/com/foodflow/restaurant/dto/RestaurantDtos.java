package com.foodflow.restaurant.dto;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class RestaurantDtos {

    private RestaurantDtos() {
    }

    public record RestaurantRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            @NotBlank @Size(max = 60) String cuisine,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Size(max = 300) String address) {
    }

    public record AvailabilityRequest(@NotNull Boolean open) {
    }

    public record RestaurantResponse(
            UUID id,
            UUID ownerId,
            String name,
            String description,
            String cuisine,
            String city,
            String address,
            boolean open,
            Instant createdAt) {
    }
}