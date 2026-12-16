package com.foodflow.menu.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import com.foodflow.menu.dto.MenuDtos.AvailabilityRequest;
import com.foodflow.menu.dto.MenuDtos.MenuItemRequest;
import com.foodflow.menu.dto.MenuDtos.MenuItemResponse;
import com.foodflow.menu.service.MenuService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/menus/{restaurantId}/items")
public class MenuController {

    private final MenuService service;

    public MenuController(MenuService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<MenuItemResponse> list(
            @PathVariable("restaurantId") UUID restaurantId,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(service.list(restaurantId, category, page, size));
    }

    @GetMapping("/{itemId}")
    public MenuItemResponse get(
            @PathVariable("restaurantId") UUID restaurantId,
            @PathVariable("itemId") UUID itemId) {
        return service.get(restaurantId, itemId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public ResponseEntity<MenuItemResponse> create(
            @PathVariable("restaurantId") UUID restaurantId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(restaurantId, AuthUser.from(jwt), request));
    }

    @PutMapping("/{itemId}")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public MenuItemResponse update(
            @PathVariable("restaurantId") UUID restaurantId,
            @PathVariable("itemId") UUID itemId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MenuItemRequest request) {
        return service.update(restaurantId, itemId, AuthUser.from(jwt), request);
    }

    @PatchMapping("/{itemId}/availability")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public MenuItemResponse setAvailability(
            @PathVariable("restaurantId") UUID restaurantId,
            @PathVariable("itemId") UUID itemId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AvailabilityRequest request) {
        return service.setAvailability(
                restaurantId, itemId, AuthUser.from(jwt), request.available());
    }

    @DeleteMapping("/{itemId}")
    @PreAuthorize("hasAnyRole('RESTAURANT_OWNER','ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable("restaurantId") UUID restaurantId,
            @PathVariable("itemId") UUID itemId,
            @AuthenticationPrincipal Jwt jwt) {
        service.delete(restaurantId, itemId, AuthUser.from(jwt));
        return ResponseEntity.noContent().build();
    }
}