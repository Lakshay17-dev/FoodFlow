package com.foodflow.order.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.foodflow.order.domain.ProcessedEvent;

public interface ProcessedEventRepository extends Repository<ProcessedEvent, UUID> {

    @Modifying
    @Query(value = "INSERT INTO processed_events (event_id, processed_at) VALUES (:id, now()) "
            + "ON CONFLICT (event_id) DO NOTHING", nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id);
}