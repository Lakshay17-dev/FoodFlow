package com.foodflow.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.menu.client.RestaurantClient;
import com.foodflow.menu.client.RestaurantClient.RestaurantInfo;
import com.foodflow.menu.domain.MenuItem;
import com.foodflow.menu.dto.MenuDtos.MenuItemRequest;
import com.foodflow.menu.dto.MenuDtos.MenuItemResponse;
import com.foodflow.menu.repository.MenuItemRepository;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    MenuItemRepository items;

    @Mock
    RestaurantClient restaurants;

    private final UUID restaurantId = UUID.randomUUID();
    private final UUID ownerId = UUID.randomUUID();

    private final MenuItemRequest request = new MenuItemRequest(
            "Paneer Tikka",
            "Grilled",
            "Starters",
            new BigDecimal("249.00"));

    private MenuService service() {
        return new MenuService(items, restaurants);
    }

    @Test
    void ownerCanAddItem() {
        when(restaurants.get(restaurantId))
                .thenReturn(new RestaurantInfo(restaurantId, ownerId, true));

        when(items.saveAndFlush(any(MenuItem.class)))
                .thenAnswer(i -> i.getArgument(0));

        AuthUser owner = new AuthUser(ownerId, Set.of("RESTAURANT_OWNER"));

        MenuItemResponse created = service().create(restaurantId, owner, request);

        assertThat(created.restaurantId()).isEqualTo(restaurantId);
        assertThat(created.price()).isEqualByComparingTo("249.00");
    }

    @Test
    void foreignOwnerCannotAddItem() {
        when(restaurants.get(restaurantId))
                .thenReturn(new RestaurantInfo(restaurantId, ownerId, true));

        AuthUser stranger = new AuthUser(
                UUID.randomUUID(), Set.of("RESTAURANT_OWNER"));

        assertThatThrownBy(() -> service().create(restaurantId, stranger, request))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        verify(items, never()).saveAndFlush(any());
    }

    @Test
    void writeIsRefusedWhenRestaurantServiceIsDown() {
        when(restaurants.get(restaurantId))
                .thenThrow(new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "RESTAURANT_SERVICE_UNAVAILABLE",
                        "down"));

        AuthUser owner = new AuthUser(ownerId, Set.of("RESTAURANT_OWNER"));

        assertThatThrownBy(() -> service().create(restaurantId, owner, request))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus())
                                .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));

        verify(items, never()).saveAndFlush(any());
    }
}