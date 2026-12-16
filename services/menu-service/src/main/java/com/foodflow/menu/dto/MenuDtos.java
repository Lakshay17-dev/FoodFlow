package com.foodflow.menu.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class MenuDtos {

    private MenuDtos() {
    }

    public record MenuItemRequest(
            @NotBlank
            @Size(max = 120)
            String name,

            @Size(max = 500)
            String description,

            @Size(max = 60)
            String category,

            @NotNull
            @DecimalMin("0.01")
            @Digits(integer = 8, fraction = 2)
            BigDecimal price
    ) {
    }

    public record AvailabilityRequest(
            @NotNull Boolean available
    ) {
    }

    public record MenuItemResponse(
            UUID id,
            UUID restaurantId,
            String name,
            String description,
            String category,
            BigDecimal price,
            boolean available
    ) {
    }
}
