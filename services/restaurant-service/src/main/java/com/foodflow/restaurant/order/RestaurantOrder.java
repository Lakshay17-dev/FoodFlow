package com.foodflow.restaurant.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "restaurant_orders")
public class RestaurantOrder {

    public enum Status {
        PENDING_DECISION, ACCEPTED, REJECTED
    }

    @Id
    @Column(name = "order_id")
    private UUID orderId;

    @Column(name = "restaurant_id", nullable = false, updatable = false)
    private UUID restaurantId;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3, columnDefinition = "char(3)")
    private String currency;

    @Column(name = "items_summary", nullable = false, length = 1000)
    private String itemsSummary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @Column(length = 300)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Version
    private long version;

    protected RestaurantOrder() {
    }

    public RestaurantOrder(UUID orderId, UUID restaurantId, UUID customerId,
                           BigDecimal totalAmount, String currency, String itemsSummary) {
        this.orderId = orderId;
        this.restaurantId = restaurantId;
        this.customerId = customerId;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.itemsSummary = itemsSummary.length() > 1000
                ? itemsSummary.substring(0, 1000) : itemsSummary;
        this.status = Status.PENDING_DECISION;
    }

    public boolean accept() {
        return decide(Status.ACCEPTED, null);
    }

    public boolean reject(String reason) {
        return decide(Status.REJECTED, reason);
    }

    private boolean decide(Status target, String why) {
        if (status != Status.PENDING_DECISION) {
            return false;
        }

        status = target;
        reason = why;
        decidedAt = Instant.now();
        return true;
    }

    public UUID getOrderId() { return orderId; }
    public UUID getRestaurantId() { return restaurantId; }
    public UUID getCustomerId() { return customerId; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrency() { return currency; }
    public String getItemsSummary() { return itemsSummary; }
    public Status getStatus() { return status; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}