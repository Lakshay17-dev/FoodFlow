package com.foodflow.messaging;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;

public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final KafkaTemplate<String, String> template;
    private final EventCodec codec;

    public EventPublisher(KafkaTemplate<String, String> template, EventCodec codec) {
        this.template = template;
        this.codec = codec;
    }

    /** Sends asynchronously. The aggregate id is the Kafka key. */
    public void publish(String topic, String eventType, UUID aggregateId, Object payload) {
        String correlationId = MDC.get("correlationId");
        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID(),
                eventType,
                1,
                Instant.now(),
                aggregateId.toString(),
                correlationId != null ? correlationId : UUID.randomUUID().toString(),
                payload);

        String json = codec.toJson(envelope);
        template.send(topic, aggregateId.toString(), json).whenComplete((result, error) -> {
            if (error != null) {
                log.error("Failed to publish {} eventId={} to {}",
                        eventType, envelope.eventId(), topic, error);
            } else {
                log.info("Published {} eventId={} to {}-{}@{}",
                        eventType,
                        envelope.eventId(),
                        topic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}