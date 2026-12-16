package com.foodflow.restaurant.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.PageResponse;
import com.foodflow.restaurant.dto.RestaurantDtos.AvailabilityRequest;
import com.foodflow.restaurant.dto.RestaurantDtos.RestaurantRequest;
import com.foodflow.restaurant.dto.RestaurantDtos.RestaurantResponse;
import com.foodflow.restaurant.service.RestaurantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/restaurants")
public class RestaurantController {

    private final RestaurantService service;

    public RestaurantController(RestaurantService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public ResponseEntity<RestaurantResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RestaurantRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(AuthUser.from(jwt), request));
    }

    @GetMapping
    public PageResponse<RestaurantResponse> search(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "cuisine", required = false) String cuisine,
            @RequestParam(name = "open", required = false) Boolean open,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "name") String sort,
            @RequestParam(name = "direction", defaultValue = "asc") String direction) {

        return PageResponse.of(service.search(
                city,
                cuisine,
                open,
                page,
                size,
                sort,
                "desc".equalsIgnoreCase(direction)
        ));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public PageResponse<RestaurantResponse> mine(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        return PageResponse.of(
                service.mine(AuthUser.from(jwt), page, size)
        );
    }

    @GetMapping("/{id}")
    public RestaurantResponse get(@PathVariable("id") UUID id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public RestaurantResponse update(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RestaurantRequest request) {

        return service.update(id, AuthUser.from(jwt), request);
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public RestaurantResponse setAvailability(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AvailabilityRequest request) {

        return service.setAvailability(
                id,
                AuthUser.from(jwt),
                request.open()
        );
    }
}