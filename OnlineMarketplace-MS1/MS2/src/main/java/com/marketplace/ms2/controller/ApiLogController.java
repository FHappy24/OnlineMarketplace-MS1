/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import com.marketplace.ms2.model.ApiRequestLog;
import com.marketplace.ms2.repository.ApiRequestLogRepository;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/activity-logs")
public class ApiLogController {

    private final ApiRequestLogRepository logRepository;
    private final WebClient ms1WebClient;

    public ApiLogController(
            ApiRequestLogRepository logRepository,
            WebClient ms1WebClient) {

        this.logRepository = logRepository;
        this.ms1WebClient = ms1WebClient;
    }

    // Returns recent API activity to administrators only.
    @GetMapping
    public Mono<ResponseEntity<List<ApiRequestLog>>> getLogs(
            @RequestHeader(
                value = HttpHeaders.AUTHORIZATION,
                required = false
            ) String authorization) {

        if (authorization == null
                || authorization.isBlank()) {

            return Mono.just(
                    ResponseEntity.status(401)
                        .<List<ApiRequestLog>>build());
        }

        // Verify ADMIN access using MS1's protected Seller API.
        return ms1WebClient.get()
                .uri("/api/sellers")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .exchangeToMono(response -> {

                    int status = response.statusCode().value();

                    if (response.statusCode().is2xxSuccessful()) {

                        return response.releaseBody()
                                .thenMany(logRepository
                                    .findTop100ByOrderByTimestampDesc())
                                .collectList()
                                .map(ResponseEntity::ok);
                    }

                    int errorStatus =
                            response.statusCode().is3xxRedirection()
                            ? 401 : status;

                    return response.releaseBody()
                            .thenReturn(
                                ResponseEntity.status(errorStatus)
                                    .<List<ApiRequestLog>>build());
                });
    }
}