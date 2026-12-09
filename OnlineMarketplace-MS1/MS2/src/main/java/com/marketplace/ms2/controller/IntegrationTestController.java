/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

package com.marketplace.ms2.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/test")
public class IntegrationTestController {

    private final WebClient ms1WebClient;

    public IntegrationTestController(WebClient ms1WebClient) {
        this.ms1WebClient = ms1WebClient;
    }

    // Tests communication with MS1 through Eureka.
    @GetMapping("/ms1")
    public Mono<ResponseEntity<String>> testConnection(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION,
                           required = false) String authorization) {

        if (authorization == null) {
            return Mono.just(
                    ResponseEntity.status(401)
                            .body("Authentication is required."));
        }

        return ms1WebClient.get()
                .uri("/api/sellers")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .exchangeToMono(response ->
                        response.toEntity(String.class));
    }
}