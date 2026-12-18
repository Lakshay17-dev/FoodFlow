package com.foodflow.order.client;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.foodflow.common.web.ApiException;

@Component
public class RemoteClients {

    private final RestClient restaurantClient;
    private final RestClient menuClient;

    public RemoteClients(
            @Qualifier("restaurantRestClient") RestClient restaurantClient,
            @Qualifier("menuRestClient") RestClient menuClient) {
        this.restaurantClient = restaurantClient;
        this.menuClient = menuClient;
    }

    public RestaurantInfo restaurant(UUID restaurantId) {
        try {
            return restaurantClient.get()
                    .uri("/api/v1/restaurants/{id}", restaurantId)
                    .retrieve()
                    .body(RestaurantInfo.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ApiException(HttpStatus.NOT_FOUND,
                        "RESTAURANT_NOT_FOUND", "Restaurant does not exist");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "RESTAURANT_SERVICE_ERROR", "Restaurant Service request failed");
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "RESTAURANT_SERVICE_UNAVAILABLE", "Restaurant Service is unavailable");
        }
    }

    public MenuItemInfo menuItem(UUID restaurantId, UUID itemId) {
        try {
            return menuClient.get()
                    .uri("/api/v1/menus/{restaurantId}/items/{itemId}",
                            restaurantId, itemId)
                    .retrieve()
                    .body(MenuItemInfo.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ApiException(HttpStatus.NOT_FOUND,
                        "MENU_ITEM_NOT_FOUND", "Menu item does not exist");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "MENU_SERVICE_ERROR", "Menu Service request failed");
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "MENU_SERVICE_UNAVAILABLE", "Menu Service is unavailable");
        }
    }

    public record RestaurantInfo(
            UUID id,
            UUID ownerId,
            String name,
            String description,
            String cuisine,
            String city,
            String address,
            boolean open) {
    }

    public record MenuItemInfo(
            UUID id,
            UUID restaurantId,
            String name,
            String description,
            String category,
            BigDecimal price,
            boolean available) {
    }
}