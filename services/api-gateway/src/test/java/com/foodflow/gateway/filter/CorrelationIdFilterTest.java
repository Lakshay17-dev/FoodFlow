package com.foodflow.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void generatesCorrelationIdWhenMissing() {

        MockServerWebExchange exchange =
                MockServerWebExchange.from(
                        MockServerHttpRequest.get("/x").build()
                );

        AtomicReference<ServerWebExchange> forwarded =
                new AtomicReference<>();

        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        String onRequest = forwarded.get()
                .getRequest()
                .getHeaders()
                .getFirst(CorrelationIdFilter.HEADER);

        String onResponse = exchange.getResponse()
                .getHeaders()
                .getFirst(CorrelationIdFilter.HEADER);

        assertThat(onRequest)
                .isNotBlank()
                .isEqualTo(onResponse);
    }

    @Test
    void preservesCorrelationIdSentByClient() {

        MockServerWebExchange exchange =
                MockServerWebExchange.from(
                        MockServerHttpRequest.get("/x")
                                .header(CorrelationIdFilter.HEADER, "abc-123")
                                .build()
                );

        AtomicReference<ServerWebExchange> forwarded =
                new AtomicReference<>();

        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertThat(
                forwarded.get().getRequest()
                        .getHeaders()
                        .getFirst(CorrelationIdFilter.HEADER)
        ).isEqualTo("abc-123");

        assertThat(
                exchange.getResponse().getHeaders()
                        .getFirst(CorrelationIdFilter.HEADER)
        ).isEqualTo("abc-123");
    }
}
