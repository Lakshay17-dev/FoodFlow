package com.foodflow.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * Common wrapper for every event on every topic.
 *
 * @param eventId unique per event; consumers use it for de-duplication
 * @param eventType event name, for example OrderCreated
 * @param eventVersion schema version of the payload
 * @param occurredAt event creation time
 * @param aggregateId business id the event is about; also the Kafka key
 * @param correlationId follows a request across services
 * @param payload typed event body
 */
public record EventEnvelope(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String aggregateId,
        String correlationId,
        Object payload) {
}