package com.foodflow.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.foodflow.messaging.Events.OrderCreated;
import com.foodflow.messaging.Events.OrderLine;

import tools.jackson.databind.json.JsonMapper;

class EventCodecTest {

    private final EventCodec codec = new EventCodec(JsonMapper.builder().build());

    @Test
    void envelopeAndPayloadSurviveARoundTrip() {
        UUID orderId = UUID.randomUUID();
        OrderCreated payload = new OrderCreated(
                orderId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                List.of(new OrderLine(UUID.randomUUID(), "Paneer Tikka", 2, new BigDecimal("249.00"))),
                new BigDecimal("498.00"),
                "INR");

        EventEnvelope sent = new EventEnvelope(
                UUID.randomUUID(),
                EventTypes.ORDER_CREATED,
                1,
                Instant.parse("2026-12-13T10:15:30Z"),
                orderId.toString(),
                "corr-1",
                payload);

        EventEnvelope received = codec.parse(codec.toJson(sent));
        OrderCreated back = codec.payload(received, OrderCreated.class);

        assertThat(received.eventId()).isEqualTo(sent.eventId());
        assertThat(received.eventType()).isEqualTo("OrderCreated");
        assertThat(back.orderId()).isEqualTo(orderId);
        assertThat(back.totalAmount()).isEqualByComparingTo("498.00");
        assertThat(back.items()).hasSize(1);
    }

    @Test
    void malformedJsonIsReportedAsParseException() {
        assertThatThrownBy(() -> codec.parse("this is not json"))
                .isInstanceOf(EventParseException.class);
    }

    @Test
    void envelopeWithoutEventIdIsRejected() {
        assertThatThrownBy(() -> codec.parse("{\"eventType\":\"OrderCreated\"}"))
                .isInstanceOf(EventParseException.class);
    }

    @Test
    void unknownFieldsAreIgnoredSoNewerProducersDoNotBreakOldConsumers() {
        String json = "{\"eventId\":\"" + UUID.randomUUID()
                + "\",\"eventType\":\"X\",\"eventVersion\":2,"
                + "\"brandNewField\":\"hello\",\"payload\":{}}";

        EventEnvelope parsed = codec.parse(json);

        assertThat(parsed.eventVersion()).isEqualTo(2);
    }
}