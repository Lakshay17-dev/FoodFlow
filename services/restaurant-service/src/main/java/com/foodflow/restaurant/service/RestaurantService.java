package com.foodflow.restaurant.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodflow.common.security.AuthUser;
import com.foodflow.common.web.ApiException;
import com.foodflow.restaurant.domain.Restaurant;
import com.foodflow.restaurant.dto.RestaurantDtos.RestaurantRequest;
import com.foodflow.restaurant.dto.RestaurantDtos.RestaurantResponse;
import com.foodflow.restaurant.repository.RestaurantRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class RestaurantService {

    private static final Set<String> SORTABLE =
            Set.of("name", "city", "cuisine", "createdAt");

    private final RestaurantRepository repository;

    public RestaurantService(RestaurantRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public RestaurantResponse create(AuthUser caller, RestaurantRequest req) {
        Restaurant restaurant = new Restaurant(
                caller.id(),
                req.name().trim(),
                req.description(),
                req.cuisine().trim(),
                req.city().trim(),
                req.address().trim()
        );

        return toResponse(saveOrConflict(restaurant));
    }

    @Transactional(readOnly = true)
    public RestaurantResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional
    public RestaurantResponse update(
            UUID id, AuthUser caller, RestaurantRequest req) {

        Restaurant restaurant = find(id);
        assertCanManage(restaurant, caller);

        restaurant.updateDetails(
                req.name().trim(),
                req.description(),
                req.cuisine().trim(),
                req.city().trim(),
                req.address().trim()
        );

        return toResponse(saveOrConflict(restaurant));
    }

    @Transactional
    public RestaurantResponse setAvailability(
            UUID id, AuthUser caller, boolean open) {

        Restaurant restaurant = find(id);
        assertCanManage(restaurant, caller);

        restaurant.setOpen(open);

        return toResponse(repository.saveAndFlush(restaurant));
    }

    @Transactional(readOnly = true)
    public Page<RestaurantResponse> search(
            String city,
            String cuisine,
            Boolean open,
            int page,
            int size,
            String sortField,
            boolean desc) {

        Specification<Restaurant> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("city")),
                        city.trim().toLowerCase()
                ));
            }

            if (cuisine != null && !cuisine.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("cuisine")),
                        cuisine.trim().toLowerCase()
                ));
            }

            if (open != null) {
                predicates.add(cb.equal(root.get("open"), open));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return repository.findAll(
                specification,
                pageable(page, size, sortField, desc)
        ).map(RestaurantService::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<RestaurantResponse> mine(
            AuthUser caller, int page, int size) {

        return repository.findByOwnerId(
                caller.id(),
                pageable(page, size, "createdAt", true)
        ).map(RestaurantService::toResponse);
    }

    private static Pageable pageable(
            int page, int size, String sortField, boolean desc) {

        String field = SORTABLE.contains(sortField) ? sortField : "name";

        Sort sort = desc
                ? Sort.by(field).descending()
                : Sort.by(field).ascending();

        return PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                sort
        );
    }

    private Restaurant find(UUID id) {
        return repository.findById(id).orElseThrow(() ->
                new ApiException(
                        HttpStatus.NOT_FOUND,
                        "RESTAURANT_NOT_FOUND",
                        "Restaurant not found"
                )
        );
    }

    static void assertCanManage(Restaurant restaurant, AuthUser caller) {
        if (!caller.isAdmin() && !restaurant.getOwnerId().equals(caller.id())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "NOT_RESTAURANT_OWNER",
                    "You do not own this restaurant"
            );
        }
    }

    private Restaurant saveOrConflict(Restaurant restaurant) {
        try {
            return repository.saveAndFlush(restaurant);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "RESTAURANT_NAME_TAKEN",
                    "You already have a restaurant with this name"
            );
        }
    }

    static RestaurantResponse toResponse(Restaurant restaurant) {
        return new RestaurantResponse(
                restaurant.getId(),
                restaurant.getOwnerId(),
                restaurant.getName(),
                restaurant.getDescription(),
                restaurant.getCuisine(),
                restaurant.getCity(),
                restaurant.getAddress(),
                restaurant.isOpen(),
                restaurant.getCreatedAt()
        );
    }
}