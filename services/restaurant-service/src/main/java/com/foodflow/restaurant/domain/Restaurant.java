package com.foodflow.restaurant.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "restaurants")
public class Restaurant {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 60)
    private String cuisine;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(name = "is_open", nullable = false)
    private boolean open;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Version
    private long version;

    protected Restaurant() {
        // Required by JPA.
    }

    public Restaurant(UUID ownerId, String name, String description,
                      String cuisine, String city, String address) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.cuisine = cuisine;
        this.city = city;
        this.address = address;
    }

    public void updateDetails(String name, String description, String cuisine,
                              String city, String address) {
        this.name = name;
        this.description = description;
        this.cuisine = cuisine;
        this.city = city;
        this.address = address;
        this.updatedAt = Instant.now();
    }

    public void setOpen(boolean open) {
        this.open = open;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCuisine() { return cuisine; }
    public String getCity() { return city; }
    public String getAddress() { return address; }
    public boolean isOpen() { return open; }
    public Instant getCreatedAt() { return createdAt; }
}