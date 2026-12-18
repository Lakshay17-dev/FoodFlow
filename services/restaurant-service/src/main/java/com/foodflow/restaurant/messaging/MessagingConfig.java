package com.foodflow.restaurant.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;

import com.foodflow.messaging.EventCodec;
import com.foodflow.messaging.EventPublisher;
import com.foodflow.messaging.KafkaErrorHandling;
import com.foodflow.messaging.Topics;

import tools.jackson.databind.json.JsonMapper;

@Configuration
public class MessagingConfig {

    @Bean
    EventCodec eventCodec(JsonMapper mapper) {
        return new EventCodec(mapper);
    }

    @Bean
    EventPublisher eventPublisher(KafkaTemplate<String, String> template, EventCodec codec) {
        return new EventPublisher(template, codec);
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        return KafkaErrorHandling.deadLetterHandler(template);
    }

    @Bean
    NewTopic restaurantEventsTopic() {
        return TopicBuilder.name(Topics.RESTAURANT_EVENTS)
                .partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic restaurantEventsDlt() {
        return TopicBuilder.name(Topics.dlt(Topics.RESTAURANT_EVENTS))
                .partitions(3).replicas(1).build();
    }
}