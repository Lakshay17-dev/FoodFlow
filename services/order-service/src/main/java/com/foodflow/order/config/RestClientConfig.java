package com.foodflow.order.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    @Primary
    RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    RestClient restaurantRestClient(
            @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder) {
        return builder.baseUrl("http://restaurant-service").build();
    }

    @Bean
    RestClient menuRestClient(
            @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder) {
        return builder.baseUrl("http://menu-service").build();
    }
}