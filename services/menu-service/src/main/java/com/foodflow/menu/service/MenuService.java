package com.foodflow.menu.service;

import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.menu.client.RestaurantClient;
import com.foodflow.menu.client.RestaurantClient.RestaurantInfo;
import com.foodflow.menu.domain.MenuItem;
import com.foodflow.menu.dto.MenuDtos.MenuItemRequest;
import com.foodflow.menu.dto.MenuDtos.MenuItemResponse;
import com.foodflow.menu.repository.MenuItemRepository;

@Service
public class MenuService {

    private final MenuItemRepository items;
    private final RestaurantClient restaurants;

    public MenuService(MenuItemRepository items, RestaurantClient restaurants) {
        this.items = items;
        this.restaurants = restaurants;
    }

    @Transactional(readOnly = true)
    public Page<MenuItemResponse> list(UUID restaurantId, String category, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by("category").ascending().and(Sort.by("name").ascending()));

        Page<MenuItem> result = (category == null || category.isBlank())
                ? items.findByRestaurantId(restaurantId, pageable)
                : items.findByRestaurantIdAndCategoryIgnoreCase(
                        restaurantId, category.trim(), pageable);

        return result.map(MenuService::toResponse);
    }

    @Transactional(readOnly = true)
    public MenuItemResponse get(UUID restaurantId, UUID itemId) {
        return toResponse(find(restaurantId, itemId));
    }

    // The remote call happens before the transaction does any writes.
    @Transactional
    public MenuItemResponse create(
            UUID restaurantId, AuthUser caller, MenuItemRequest req) {
        assertCanManage(restaurantId, caller);

        MenuItem item = new MenuItem(
                restaurantId,
                req.name().trim(),
                req.description(),
                categoryOf(req),
                req.price());

        return toResponse(saveOrConflict(item));
    }

    @Transactional
    public MenuItemResponse update(
            UUID restaurantId, UUID itemId, AuthUser caller, MenuItemRequest req) {
        assertCanManage(restaurantId, caller);

        MenuItem item = find(restaurantId, itemId);
        item.updateDetails(
                req.name().trim(),
                req.description(),
                categoryOf(req),
                req.price());

        return toResponse(saveOrConflict(item));
    }

    @Transactional
    public MenuItemResponse setAvailability(
            UUID restaurantId, UUID itemId, AuthUser caller, boolean available) {
        assertCanManage(restaurantId, caller);

        MenuItem item = find(restaurantId, itemId);
        item.setAvailable(available);

        return toResponse(items.saveAndFlush(item));
    }

    @Transactional
    public void delete(UUID restaurantId, UUID itemId, AuthUser caller) {
        assertCanManage(restaurantId, caller);
        items.delete(find(restaurantId, itemId));
    }

    private void assertCanManage(UUID restaurantId, AuthUser caller) {
        RestaurantInfo info = restaurants.get(restaurantId);

        if (!caller.isAdmin() && !info.ownerId().equals(caller.id())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_RESTAURANT_OWNER",
                    "You do not own this restaurant");
        }
    }

    private MenuItem find(UUID restaurantId, UUID itemId) {
        return items.findByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MENU_ITEM_NOT_FOUND",
                        "Menu item not found"));
    }

    private MenuItem saveOrConflict(MenuItem item) {
        try {
            return items.saveAndFlush(item);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "MENU_ITEM_NAME_TAKEN",
                    "This restaurant already has an item with that name");
        }
    }

    private static String categoryOf(MenuItemRequest req) {
        return (req.category() == null || req.category().isBlank())
                ? "General"
                : req.category().trim();
    }

    static MenuItemResponse toResponse(MenuItem m) {
        return new MenuItemResponse(
                m.getId(),
                m.getRestaurantId(),
                m.getName(),
                m.getDescription(),
                m.getCategory(),
                m.getPrice(),
                m.isAvailable());
    }
}