/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    // Creates a WebClient builder with Eureka load balancing.
    @Bean
    @LoadBalanced
    public WebClient.Builder loadBalancedWebClientBuilder() {
        return WebClient.builder();
    }

    // Creates a shared WebClient for communicating with MS1.
    @Bean
    public WebClient ms1WebClient(
            @LoadBalanced WebClient.Builder builder,
            @Value("${marketplace.ms1.base-url}") String baseUrl) {

        return builder.baseUrl(baseUrl).build();
    }
}