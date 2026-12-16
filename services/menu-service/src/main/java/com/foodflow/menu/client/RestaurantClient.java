package com.foodflow.menu.client;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.foodflow.common.web.ApiException;

/** Calls Restaurant Service by name; Eureka and the load balancer resolve the address. */
@Component
public class RestaurantClient {

    public record RestaurantInfo(UUID id, UUID ownerId, boolean open) {
    }

    private final RestClient restClient;

    public RestaurantClient(RestClient restaurantRestClient) {
        this.restClient = restaurantRestClient;
    }

    public RestaurantInfo get(UUID restaurantId) {
        try {
            RestaurantInfo info = restClient.get()
                    .uri("/api/v1/restaurants/{id}", restaurantId)
                    .retrieve()
                    .body(RestaurantInfo.class);
            if (info == null) {
                throw unavailable();
            }
            return info;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RESTAURANT_NOT_FOUND", "Restaurant not found");
        } catch (RestClientException e) {
            throw unavailable();
        }
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "RESTAURANT_SERVICE_UNAVAILABLE",
                "Restaurant service is unavailable, please retry shortly");
    }
}