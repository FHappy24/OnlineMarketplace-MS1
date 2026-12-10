/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.filter;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.HandlerMapping;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.marketplace.ms2.model.ApiRequestLog;
import com.marketplace.ms2.repository.ApiRequestLogRepository;

import reactor.core.publisher.Mono;

@Component
public class ApiLoggingFilter implements WebFilter {

    private static final Logger logger =
            LoggerFactory.getLogger(ApiLoggingFilter.class);

    private final ApiRequestLogRepository logRepository;

    public ApiLoggingFilter(
            ApiRequestLogRepository logRepository) {

        this.logRepository = logRepository;
    }

    // Intercepts API requests and records their results.
    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            WebFilterChain chain) {

        String path = exchange.getRequest()
                .getPath().value();

        HttpMethod method = exchange.getRequest().getMethod();

        // Exclude authentication, dashboard and CORS requests.
        if (!path.startsWith("/api/")
                || path.startsWith("/api/auth/")
                || path.startsWith("/api/activity-logs")
                || HttpMethod.OPTIONS.equals(method)) {

            return chain.filter(exchange);
        }

        long startTime = System.nanoTime();

        // Record the response status before sending the response.
        exchange.getResponse().beforeCommit(() ->
                saveRequestLog(exchange, method, startTime));

        return chain.filter(exchange);
    }

    // Saves request metadata without collecting sensitive data.
    private Mono<Void> saveRequestLog(
            ServerWebExchange exchange,
            HttpMethod method,
            long startTime) {

        return Mono.defer(() -> {

            long responseTime = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - startTime);

            var responseStatus =
                    exchange.getResponse().getStatusCode();

            int status = responseStatus == null
                    ? 200 : responseStatus.value();

            Object routePattern = exchange.getAttribute(
                    HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);

            String endpoint = routePattern == null
                    ? "[unmatched route]"
                    : routePattern.toString();

            ApiRequestLog log = new ApiRequestLog(
                    null,
                    method.name(),
                    endpoint,
                    status,
                    responseTime,
                    Instant.now()
            );

            return logRepository.save(log)
                    .timeout(Duration.ofMillis(750))
                    .then();

        }).onErrorResume(error -> {

            // Logging failures must not break marketplace APIs.
            logger.warn("Unable to save API activity log.");

            return Mono.empty();
        });
    }
}