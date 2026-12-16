package com.foodflow.restaurant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.restaurant.domain.Restaurant;
import com.foodflow.restaurant.dto.RestaurantDtos.RestaurantRequest;
import com.foodflow.restaurant.dto.RestaurantDtos.RestaurantResponse;
import com.foodflow.restaurant.repository.RestaurantRepository;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

    @Mock
    RestaurantRepository repository;

    private final UUID ownerId = UUID.randomUUID();

    private final RestaurantRequest request =
            new RestaurantRequest(
                    "Spice Hub",
                    "Curries",
                    "Indian",
                    "Pune",
                    "MG Road 1"
            );

    private RestaurantService service() {
        return new RestaurantService(repository);
    }

    @Test
    void createAssignsCallerAsOwner() {
        when(repository.saveAndFlush(any(Restaurant.class)))
                .thenAnswer(i -> i.getArgument(0));

        AuthUser owner = new AuthUser(
                ownerId,
                Set.of("RESTAURANT_OWNER")
        );

        RestaurantResponse created = service().create(owner, request);

        assertThat(created.ownerId()).isEqualTo(ownerId);
        assertThat(created.open()).isFalse();
    }

    @Test
    void anotherOwnerCannotUpdate() {
        Restaurant existing = new Restaurant(
                ownerId,
                "Spice Hub",
                null,
                "Indian",
                "Pune",
                "MG Road 1"
        );

        when(repository.findById(existing.getId()))
                .thenReturn(Optional.of(existing));

        AuthUser stranger = new AuthUser(
                UUID.randomUUID(),
                Set.of("RESTAURANT_OWNER")
        );

        assertThatThrownBy(
                () -> service().update(existing.getId(), stranger, request)
        ).isInstanceOfSatisfying(
                ApiException.class,
                e -> assertThat(e.getStatus())
                        .isEqualTo(HttpStatus.FORBIDDEN)
        );
    }

    @Test
    void adminCanUpdateAnyRestaurant() {
        Restaurant existing = new Restaurant(
                ownerId,
                "Old",
                null,
                "Indian",
                "Pune",
                "MG Road 1"
        );

        when(repository.findById(existing.getId()))
                .thenReturn(Optional.of(existing));

        when(repository.saveAndFlush(any(Restaurant.class)))
                .thenAnswer(i -> i.getArgument(0));

        AuthUser admin = new AuthUser(
                UUID.randomUUID(),
                Set.of("ADMIN")
        );

        RestaurantResponse updated =
                service().update(existing.getId(), admin, request);

        assertThat(updated.name()).isEqualTo("Spice Hub");
    }

    @Test
    void unknownRestaurantReturnsNotFound() {
        UUID id = UUID.randomUUID();

        when(repository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().get(id))
                .isInstanceOfSatisfying(
                        ApiException.class,
                        e -> assertThat(e.getStatus())
                                .isEqualTo(HttpStatus.NOT_FOUND)
                );
    }
}