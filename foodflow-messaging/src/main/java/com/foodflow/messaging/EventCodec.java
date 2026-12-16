package com.foodflow.messaging;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

public class EventCodec {

    private final JsonMapper mapper;

    public EventCodec(JsonMapper mapper) {
        this.mapper = mapper;
    }

    public String toJson(EventEnvelope envelope) {
        try {
            return mapper.writeValueAsString(envelope);
        } catch (JacksonException e) {
            throw new EventParseException("Cannot serialize event " + envelope.eventType(), e);
        }
    }

    public EventEnvelope parse(String json) {
        try {
            EventEnvelope envelope = mapper.readValue(json, EventEnvelope.class);
            if (envelope == null || envelope.eventId() == null || envelope.eventType() == null) {
                throw new EventParseException("Event is missing eventId or eventType", null);
            }
            return envelope;
        } catch (JacksonException e) {
            throw new EventParseException("Malformed event JSON", e);
        }
    }

    public <T> T payload(EventEnvelope envelope, Class<T> type) {
        try {
            T value = mapper.convertValue(envelope.payload(), type);
            if (value == null) {
                throw new EventParseException("Event " + envelope.eventType() + " has no payload", null);
            }
            return value;
        } catch (EventParseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new EventParseException("Payload does not match " + type.getSimpleName(), e);
        }
    }
}