package com.foodflow.order.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.foodflow.order.domain.Order;
import com.foodflow.order.domain.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    @Query("select o from Order o left join fetch o.items where o.id = :id")
    Optional<Order> findWithItemsById(@Param("id") UUID id);

    Optional<Order> findByCustomerIdAndIdempotencyKey(
            UUID customerId, String idempotencyKey);

    default Optional<Order> findByCustomerAndKey(
            UUID customerId, String idempotencyKey) {
        return findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
    }

    Page<Order> findByCustomerId(UUID customerId, Pageable pageable);

    Page<Order> findByCustomerIdAndStatus(
            UUID customerId, OrderStatus status, Pageable pageable);
}